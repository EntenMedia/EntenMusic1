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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateLogicTest {

    private fun v(text: String) = AppVersion.parse(text)!!

    @Test
    fun versionsCompareByNumber() {
        assertTrue(v("v0.10.0") > v("0.9.9"))
        assertTrue(v("1.0") > v("0.99.99"))
        assertEquals(v("1.0"), v("v1.0.0"))
        assertTrue(v("0.2.0") > v("0.2.0-beta"))
        assertTrue(v("0.2.1-beta") > v("0.2.0"))
    }

    @Test
    fun aTagThatIsNoVersionIsNotCompared() {
        assertNull(AppVersion.parse("latest"))
        assertNull(AppVersion.parse(""))
        assertNull(AppVersion.parse("v1..2"))
    }

    private val release = """
        {"tag_name":"v0.2.0","draft":false,"body":"Neu: KI-Ente","assets":[
          {"name":"EntenMusic-v0.2.0.apk","size":1234,"browser_download_url":"https://example.org/a.apk"},
          {"name":"EntenMusic-v0.2.0.apk.sha256","size":90,"browser_download_url":"https://example.org/a.sha256"}
        ]}
    """.trimIndent()

    @Test
    fun aReleaseWithApkAndChecksumIsRead() {
        val info = ReleaseInfo.parse(release)!!
        assertEquals("v0.2.0", info.tag)
        assertEquals("https://example.org/a.apk", info.apkUrl)
        assertEquals("https://example.org/a.sha256", info.sha256Url)
        assertEquals(1234L, info.apkSize)
        assertEquals("Neu: KI-Ente", info.notes)
    }

    @Test
    fun withoutChecksumThereIsNoUpdate() {
        assertNull(ReleaseInfo.parse(release.replace("a.apk.sha256", "other.txt").replace(".apk.sha256", ".txt")))
    }

    @Test
    fun draftsAndGarbageAreNoUpdate() {
        assertNull(ReleaseInfo.parse(release.replace("\"draft\":false", "\"draft\":true")))
        assertNull(ReleaseInfo.parse("""{"message":"Not Found"}"""))
        assertNull(ReleaseInfo.parse("not json"))
        assertNull(ReleaseInfo.parse("[]"))
    }

    @Test
    fun sha256IsComputedOverTheWholeStream() {
        // Known value for "abc"
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Checksum.sha256Of("abc".byteInputStream()),
        )
    }

    @Test
    fun theExpectedHashIsReadFromASha256sumLine() {
        val hash = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad"
        assertEquals(hash, Checksum.expectedFrom("$hash  EntenMusic-v0.2.0.apk\n"))
        assertEquals(hash, Checksum.expectedFrom("\n" + hash.uppercase()))
        assertNull(Checksum.expectedFrom("<html>Not Found</html>"))
        assertNull(Checksum.expectedFrom(""))
        assertNull(Checksum.expectedFrom("abc123"))
    }

    @Test
    fun aMissingOrDifferentHashNeverMatches() {
        assertFalse(Checksum.matches(null, "aa"))
        assertFalse(Checksum.matches("aa", "ab"))
        assertTrue(Checksum.matches("AA", "aa"))
        assertNotNull(Checksum.expectedFrom("0".repeat(64)))
    }
}
