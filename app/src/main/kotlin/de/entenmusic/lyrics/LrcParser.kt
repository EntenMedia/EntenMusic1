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

/** One line of lyrics and when it starts. */
data class LrcLine(val timeMs: Long, val text: String)

/**
 * Reads lyrics in the LRC format (`[mm:ss.xx] text`, as LRCLIB serves them). Lines with several time
 * tags count once per tag, tags like `[ar:Artist]` and empty lines of the head are skipped, a missing
 * or odd time makes the line count as not timed and it is left out. The result is sorted by time.
 */
object LrcParser {

    private val tag = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(text: String): List<LrcLine> =
        text.lineSequence()
            .flatMap { line ->
                val tags = tag.findAll(line).toList()
                if (tags.isEmpty()) return@flatMap emptySequence()
                val words = line.substring(tags.last().range.last + 1).trim()
                tags.asSequence().map { LrcLine(it.toMillis(), words) }
            }
            .sortedBy { it.timeMs }
            .toList()

    /** The index of the line that is sung at [positionMs], `-1` before the first one. */
    fun activeIndex(lines: List<LrcLine>, positionMs: Long): Int {
        var low = 0
        var high = lines.lastIndex
        var found = -1
        while (low <= high) {
            val middle = (low + high) / 2
            if (lines[middle].timeMs <= positionMs) {
                found = middle
                low = middle + 1
            } else {
                high = middle - 1
            }
        }
        return found
    }

    private fun MatchResult.toMillis(): Long {
        val minutes = groupValues[1].toLong()
        val seconds = groupValues[2].toLong()
        val fraction = groupValues[3]
        // "5" is half a second, "05" and "050" are 50 milliseconds: the digits are a decimal fraction
        val millis = if (fraction.isEmpty()) 0L else (("0.$fraction").toDouble() * 1000).toLong()
        return (minutes * 60 + seconds) * 1000 + millis
    }
}
