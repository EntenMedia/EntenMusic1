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
package de.entenmusic.update

import java.io.InputStream
import java.security.MessageDigest

/** SHA-256 of a download and the check against the `.sha256` file of the release. */
object Checksum {

    /** The hex SHA-256 of everything [input] gives, which is read to its end but not closed. */
    fun sha256Of(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(BUFFER)
        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            digest.update(buffer, 0, read)
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /**
     * The hash in a `sha256sum` line, `<64 hex>  <name>`, or just the hash. `null` when there is
     * none: a file that doesn't look like a hash is no reason to trust the download.
     */
    fun expectedFrom(text: String): String? {
        val first = text.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return null
        val candidate = first.split(Regex("\\s+")).first().lowercase()
        return candidate.takeIf { HEX_64.matches(it) }
    }

    /** Equal hashes, ignoring case. A missing expected hash never matches. */
    fun matches(expected: String?, actual: String): Boolean =
        expected != null && expected.equals(actual, ignoreCase = true)

    private val HEX_64 = Regex("[0-9a-f]{64}")
    private const val BUFFER = 64 * 1024
}
