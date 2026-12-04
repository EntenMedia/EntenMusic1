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
package de.entenmusic.charts

/**
 * Finds the album of a chart entry among the albums YouTube Music's search returned. An album is
 * taken only when its title is the same (without a "(Deluxe Version)" or "[Remastered]" at the end,
 * and ignoring case) and one of the artists is the same, so a wrong album never plays.
 */
object AlbumMatcher {

    class Candidate(val name: String, val artists: List<String>)

    /** The index of the first fitting candidate, `-1` when none fits. */
    fun pick(title: String, artists: List<String>, candidates: List<Candidate>): Int {
        val wantedTitle = normalize(title)
        val wantedArtists = artists.map(::normalize).filter { it.isNotEmpty() }
        return candidates.indexOfFirst { candidate ->
            normalize(candidate.name) == wantedTitle &&
                    candidate.artists.map(::normalize).any { it in wantedArtists }
        }
    }

    private fun normalize(text: String) =
        text.replace(Regex("""\s*[(\[][^)\]]*[)\]]\s*$"""), "")
            .replace(Regex("""\s+-\s+(EP|Single)$""", RegexOption.IGNORE_CASE), "")
            .trim()
            .lowercase()
}
