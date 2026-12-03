/*
 * EntenMusic
 * Copyright (C) 2026 EntenMusic contributors
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package de.entenmusic.backup

import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** What went wrong reading an encrypted backup. */
sealed class BackupCryptoException(message: String) : Exception(message) {
    /** The file doesn't start like a backup of this app. */
    class NotABackup : BackupCryptoException("Not an EntenMusic backup")

    /** Wrong password, or the file was changed or damaged: AES-GCM can't tell these apart. */
    class WrongPasswordOrDamaged : BackupCryptoException("Wrong password or damaged file")
}

/**
 * Password based encryption of a backup: AES-256-GCM with a key from the password by PBKDF2
 * (HMAC-SHA-256). Salt and IV are random per backup. The header is authenticated too, so a changed
 * iteration count fails like a wrong password. The key is never stored.
 *
 * Layout: `ENTBK1`, iterations (4 bytes), salt (16), IV (12), then the encrypted data with the
 * GCM tag at its end.
 */
object BackupCrypto {

    const val DEFAULT_ITERATIONS = 300_000
    const val MIN_PASSWORD_LENGTH = 8

    private val MAGIC = "ENTBK1".toByteArray(Charsets.US_ASCII)
    private const val SALT = 16
    private const val IV = 12
    private const val HEADER = 6 + 4 + SALT + IV
    private const val MIN_ITERATIONS = 10_000
    private const val MAX_ITERATIONS = 2_000_000
    private val random = SecureRandom()

    fun encrypt(plain: ByteArray, password: CharArray, iterations: Int = DEFAULT_ITERATIONS): ByteArray {
        require(password.size >= MIN_PASSWORD_LENGTH) { "The password needs at least $MIN_PASSWORD_LENGTH characters" }
        require(iterations in MIN_ITERATIONS..MAX_ITERATIONS) { "Iterations out of range" }

        val salt = ByteArray(SALT).also(random::nextBytes)
        val iv = ByteArray(IV).also(random::nextBytes)
        val header = ByteBuffer.allocate(HEADER)
            .put(MAGIC).putInt(iterations).put(salt).put(iv).array()

        val cipher = cipher(Cipher.ENCRYPT_MODE, password, salt, iterations, iv)
        cipher.updateAAD(header, 0, HEADER - IV)
        return header + cipher.doFinal(plain)
    }

    /** @throws BackupCryptoException when [data] is no backup or the password doesn't open it */
    fun decrypt(data: ByteArray, password: CharArray): ByteArray {
        if (data.size < HEADER + 16 || !data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw BackupCryptoException.NotABackup()
        }
        val buffer = ByteBuffer.wrap(data, MAGIC.size, HEADER - MAGIC.size)
        val iterations = buffer.int
        if (iterations !in MIN_ITERATIONS..MAX_ITERATIONS) throw BackupCryptoException.NotABackup()
        val salt = ByteArray(SALT)
        buffer.get(salt)
        val iv = ByteArray(IV)
        buffer.get(iv)

        return try {
            val cipher = cipher(Cipher.DECRYPT_MODE, password, salt, iterations, iv)
            cipher.updateAAD(data, 0, HEADER - IV)
            cipher.doFinal(data, HEADER, data.size - HEADER)
        } catch (_: AEADBadTagException) {
            throw BackupCryptoException.WrongPasswordOrDamaged()
        } catch (_: GeneralSecurityException) {
            throw BackupCryptoException.WrongPasswordOrDamaged()
        }
    }

    private fun cipher(mode: Int, password: CharArray, salt: ByteArray, iterations: Int, iv: ByteArray): Cipher {
        val key = Pbkdf2.sha256(password, salt, iterations, 32)
        try {
            return Cipher.getInstance("AES/GCM/NoPadding")
                .apply { init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv)) }
        } finally {
            key.fill(0)
        }
    }
}

/**
 * PBKDF2 with HMAC-SHA-256, written out because the platform's own name for it only exists from
 * Android 8 and the app runs on 7.
 */
internal object Pbkdf2 {

    fun sha256(password: CharArray, salt: ByteArray, iterations: Int, lengthBytes: Int): ByteArray {
        require(password.isNotEmpty()) { "An empty password has no key" }
        require(iterations >= 1 && lengthBytes >= 1)

        val passwordBytes = String(password).toByteArray(Charsets.UTF_8)
        try {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(passwordBytes, "HmacSHA256"))
            val blocks = (lengthBytes + 31) / 32
            val out = ByteArray(blocks * 32)
            for (block in 1..blocks) {
                mac.update(salt)
                mac.update(ByteBuffer.allocate(4).putInt(block).array())
                var u = mac.doFinal()
                val t = u.copyOf()
                repeat(iterations - 1) {
                    u = mac.doFinal(u)
                    for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
                }
                t.copyInto(out, (block - 1) * 32)
            }
            return out.copyOf(lengthBytes)
        } finally {
            passwordBytes.fill(0)
        }
    }
}
