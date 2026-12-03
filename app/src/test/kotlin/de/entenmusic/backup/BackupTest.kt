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

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class BackupTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val password = "correct horse".toCharArray()
    private val fast = 10_000

    @Test
    fun pbkdf2MatchesThePlatformsImplementation() {
        for ((pw, salt, iterations) in listOf(
            Triple("password", "salt", 1),
            Triple("password", "salt", 2),
            Triple("pässwörd with spaces", "another salt value", 1000),
        )) {
            val expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(PBEKeySpec(pw.toCharArray(), salt.toByteArray(), iterations, 256 /* bits */)).encoded
            assertArrayEquals(expected, Pbkdf2.sha256(pw.toCharArray(), salt.toByteArray(), iterations, 32))
        }
    }

    @Test
    fun anEncryptedBackupOpensWithThePassword() {
        val plain = ByteArray(5000) { (it % 251).toByte() }
        val encrypted = BackupCrypto.encrypt(plain, password, fast)
        assertTrue(encrypted.size > plain.size)
        assertArrayEquals(plain, BackupCrypto.decrypt(encrypted, password))
    }

    @Test
    fun theSameDataEncryptsDifferentlyEveryTime() {
        val plain = "same".toByteArray()
        val a = BackupCrypto.encrypt(plain, password, fast)
        val b = BackupCrypto.encrypt(plain, password, fast)
        assertTrue(!a.contentEquals(b))
    }

    @Test
    fun aWrongPasswordIsRefused() {
        val encrypted = BackupCrypto.encrypt("secret".toByteArray(), password, fast)
        assertThrows(BackupCryptoException.WrongPasswordOrDamaged::class.java) {
            BackupCrypto.decrypt(encrypted, "wrong password".toCharArray())
        }
    }

    @Test
    fun aChangedFileIsRefusedEverywhere() {
        val encrypted = BackupCrypto.encrypt("secret data".toByteArray(), password, fast)
        // In the data, in the tag, in the salt and in the iteration count
        for (index in listOf(encrypted.size - 1, encrypted.size - 20, 12, 8)) {
            val damaged = encrypted.copyOf().also { it[index] = (it[index].toInt() xor 1).toByte() }
            assertThrows(BackupCryptoException::class.java) { BackupCrypto.decrypt(damaged, password) }
        }
    }

    @Test
    fun somethingThatIsNoBackupIsRecognised() {
        assertThrows(BackupCryptoException.NotABackup::class.java) {
            BackupCrypto.decrypt("PK\u0003\u0004 a zip file and no backup at all".toByteArray(), password)
        }
        assertThrows(BackupCryptoException.NotABackup::class.java) { BackupCrypto.decrypt(ByteArray(3), password) }
    }

    @Test
    fun aShortPasswordIsRefusedBeforeAnythingIsWritten() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCrypto.encrypt("x".toByteArray(), "short".toCharArray(), fast)
        }
    }

    private fun file(name: String, text: String) = folder.newFile(name).also { it.writeText(text) }

    @Test
    fun anArchiveUnpacksToWhatWasPacked() {
        val meta = BackupMeta(databaseVersion = 7, appVersion = "0.1.0", createdAtMillis = 123L)
        val global = file("global", "global prefs")
        val profile = file("profile", "profile prefs")
        val bytes = BackupArchive.pack(
            meta,
            file("db", "the database"),
            mapOf("global.preferences_pb" to global, "profiles/a/preferences.preferences_pb" to profile),
        )

        val out = BackupArchive.unpack(bytes, File(folder.root, "out"), isPreferencePath = { true })
        assertEquals(meta, out.meta)
        assertEquals("the database", out.database.readText())
        assertEquals("global prefs", File(out.preferences, "global.preferences_pb").readText())
        assertEquals("profile prefs", File(out.preferences, "profiles/a/preferences.preferences_pb").readText())
    }

    private fun zip(vararg entries: Pair<String, String>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { z ->
            entries.forEach { (name, text) ->
                z.putNextEntry(ZipEntry(name)); z.write(text.toByteArray()); z.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private val meta = BackupMeta(1, "0.1.0", 1L).toText()

    @Test
    fun anEntryThatLeavesTheFolderIsRefused() {
        val bytes = zip("meta.txt" to meta, "database.db" to "d", "prefs/../../evil" to "x")
        assertThrows(IOException::class.java) {
            BackupArchive.unpack(bytes, File(folder.root, "out"), isPreferencePath = { true })
        }
        assertTrue(!File(folder.root, "evil").exists())
    }

    @Test
    fun onlyKnownPreferencePathsAreWritten() {
        val bytes = zip("meta.txt" to meta, "database.db" to "d", "prefs/ok" to "1", "prefs/other" to "2", "stray.txt" to "3")
        val out = BackupArchive.unpack(bytes, File(folder.root, "out"), isPreferencePath = { it == "ok" })
        assertTrue(File(out.preferences, "ok").isFile)
        assertTrue(!File(out.preferences, "other").exists())
        assertTrue(!File(folder.root, "out/stray.txt").exists())
    }

    @Test
    fun anArchiveWithoutDatabaseOrMetaIsNotABackup() {
        assertThrows(IOException::class.java) {
            BackupArchive.unpack(zip("meta.txt" to meta), File(folder.root, "a"), { true })
        }
        assertThrows(IOException::class.java) {
            BackupArchive.unpack(zip("database.db" to "d"), File(folder.root, "b"), { true })
        }
    }

    @Test
    fun metaIsReadBack() {
        assertNotNull(BackupMeta.parse(meta))
        assertNull(BackupMeta.parse("format=2\ndatabaseVersion=1\ncreated=1\n"))
        assertNull(BackupMeta.parse("nonsense"))
    }
}
