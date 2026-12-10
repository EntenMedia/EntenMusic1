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

package de.entenmusic.lyrics

import me.knighthat.kreate3.lyrics.FoundLyrics
import me.knighthat.kreate3.model.LyricsProvider
import me.knighthat.kreate3.model.LyricsSync
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricsStoreTest {

    @Test
    fun `lyrics survive writing and reading`() {
        val lyrics = FoundLyrics("[00:01.00]Hallo\n[00:05.00]Welt", LyricsSync.LINE, LyricsProvider.LRCLIB, "Quelle: LRCLIB")
        assertEquals(lyrics, LyricsStore.decode(LyricsStore.encode(lyrics)))
    }

    @Test
    fun `a missing credit stays missing`() {
        val lyrics = FoundLyrics("Text", LyricsSync.NONE, LyricsProvider.FILE, null)
        assertNull(LyricsStore.decode(LyricsStore.encode(lyrics))!!.credit)
    }

    @Test
    fun `an empty text gives no lyrics`() {
        assertNull(LyricsStore.decode("""{"provider":"FILE","sync":"NONE","text":"  "}"""))
    }

    @Test
    fun `the file name is safe and differs by song`() {
        val a = LyricsStore.fileName("../etc/passwd")
        val b = LyricsStore.fileName("abc")
        assertNotEquals(a, b)
        assertEquals(true, a.matches(Regex("[0-9a-f]{40}\\.json")))
    }

    @Test
    fun `chosen sources keep their order, unknown names go and nothing saved gives all`() {
        assertEquals(LyricsSettings.CHOOSABLE, LyricsSettings.decodeSources(null))
        assertEquals(
            listOf(LyricsProvider.LRCLIB, LyricsProvider.BETTER_LYRICS),
            LyricsSettings.decodeSources("LRCLIB,GIBTS_NICHT,BETTER_LYRICS,LRCLIB"),
        )
        assertEquals(emptyList<LyricsProvider>(), LyricsSettings.decodeSources(""))
    }
}
