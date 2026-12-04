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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LrcParserTest {

    @Test
    fun readsTimesAndText() {
        val lines = LrcParser.parse("[00:12.50] Hallo\n[01:02.05]Welt")
        assertEquals(listOf(LrcLine(12_500, "Hallo"), LrcLine(62_050, "Welt")), lines)
    }

    @Test
    fun skipsInfoTagsAndLinesWithoutTime() {
        val lines = LrcParser.parse("[ar:Wer]\n[ti:Was]\nohne Zeit\n[00:01.00]Eins")
        assertEquals(listOf(LrcLine(1_000, "Eins")), lines)
    }

    @Test
    fun aLineWithSeveralTagsCountsForEach() {
        val lines = LrcParser.parse("[00:30.00][00:10.00]Refrain")
        assertEquals(listOf(LrcLine(10_000, "Refrain"), LrcLine(30_000, "Refrain")), lines)
    }

    @Test
    fun theFractionIsADecimalFraction() {
        assertEquals(500L, LrcParser.parse("[00:00.5]a").single().timeMs)
        assertEquals(50L, LrcParser.parse("[00:00.05]a").single().timeMs)
        assertEquals(50L, LrcParser.parse("[00:00.050]a").single().timeMs)
    }

    @Test
    fun anEmptyLineIsKeptAsABreak() {
        assertEquals(listOf(LrcLine(5_000, "")), LrcParser.parse("[00:05.00]"))
    }

    @Test
    fun theActiveLineIsTheLastOneStarted() {
        val lines = LrcParser.parse("[00:10.00]a\n[00:20.00]b\n[00:30.00]c")
        assertEquals(-1, LrcParser.activeIndex(lines, 9_999))
        assertEquals(0, LrcParser.activeIndex(lines, 10_000))
        assertEquals(1, LrcParser.activeIndex(lines, 25_000))
        assertEquals(2, LrcParser.activeIndex(lines, 999_999))
        assertEquals(-1, LrcParser.activeIndex(emptyList(), 5))
    }

    @Test
    fun readsAnAnswerOfLrclib() {
        val body = """{"id":1,"instrumental":false,"plainLyrics":"a\nb","syncedLyrics":"[00:01.00]a"}"""
        assertEquals(LrcLibLyrics("a\nb", "[00:01.00]a"), LrcLibClient.parseOne(body))
    }

    @Test
    fun anInstrumentalOrEmptyAnswerHasNoLyrics() {
        assertNull(LrcLibClient.parseOne("""{"instrumental":true,"plainLyrics":"x"}"""))
        assertNull(LrcLibClient.parseOne("""{"instrumental":false,"plainLyrics":null,"syncedLyrics":null}"""))
        assertNull(LrcLibClient.parseOne("kein json"))
    }

    @Test
    fun theSearchTakesTheFirstWithLyricsAndAFittingLength() {
        val body = """[
            {"duration":200,"plainLyrics":"zu kurz","syncedLyrics":null},
            {"duration":355,"plainLyrics":null,"syncedLyrics":null},
            {"duration":357,"plainLyrics":"passt","syncedLyrics":"[00:01.00]passt"}]"""
        assertEquals(LrcLibLyrics("passt", "[00:01.00]passt"), LrcLibClient.parseSearch(body, 355))
        assertNull(LrcLibClient.parseSearch(body, 100))
    }
}
