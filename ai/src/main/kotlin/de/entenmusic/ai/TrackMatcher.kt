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
package de.entenmusic.ai

import java.text.Normalizer
import kotlin.math.abs

/** A song looked for by title and artists, from a chart or another service's playlist. */
data class WantedTrack(
    val title: String,
    val artists: List<String>,
    val durationSeconds: Int? = null,
)

/**
 * Finds the song of a service among search results by title and artists, the way the Spotify
 * import and the charts need it. It does not guess: a song is only taken when its title is the
 * same (after dropping noise like "(feat. X)" or "- Remastered 2011") and it shares an artist. Other
 * versions, "(Live)" or "(Remix)", are other songs and do not match a plain title. Durations that
 * are far apart rule a song out, close ones win over others.
 */
object TrackMatcher {

    /** A longer difference is another version of the song. */
    const val MAX_DURATION_DIFF_SECONDS = 30

    // " - Remastered 2011", " - 2011 Remaster", " - Single Version", " - Radio Edit", " - Mono"
    private val TITLE_SUFFIX = Regex(
        """\s[-–—]\s*(?:\d{4}\s+)?(?:remaster(?:ed)?(?:\s+\d{4})?|single version|album version|radio edit|stereo|mono)\b.*$""",
        RegexOption.IGNORE_CASE,
    )
    private val DIACRITICS = Regex("""\p{Mn}+""")

    /** The best of [candidates] for [wanted], `null` when none is the song. */
    fun best(wanted: WantedTrack, candidates: List<Track>): Track? {
        val wantedTitle = titleKey(wanted.title)
        val wantedArtists = wanted.artists.map(::fold).filter { it.isNotEmpty() }
        if (wantedTitle.isEmpty() || wantedArtists.isEmpty()) return null

        var best: Track? = null
        var bestScore = Int.MIN_VALUE
        for (candidate in candidates) {
            if (titleKey(candidate.title) != wantedTitle) continue
            if (!sharesArtist(wantedArtists, candidate)) continue

            val score = durationScore(wanted.durationSeconds, candidate.durationSeconds)
                ?: continue
            // Strictly better only, so the first of equals (the search's own order) stays
            if (score > bestScore) {
                best = candidate
                bestScore = score
            }
        }
        return best
    }

    private fun titleKey(title: String) = fold(TITLE_SUFFIX.replace(title, ""))

    private fun sharesArtist(wantedArtists: List<String>, candidate: Track): Boolean {
        val have = candidate.artists.map(::fold).filter { it.isNotEmpty() }
        return wantedArtists.any { wanted ->
            have.any { it == wanted || it.contains(wanted) || wanted.contains(it) }
        }
    }

    /** `null` when the lengths are too far apart, otherwise a higher score for closer ones. A song
     * of unknown length scores 0, below any whose length is known to be close. */
    private fun durationScore(wanted: Int?, candidate: Int?): Int? {
        if (wanted == null || candidate == null) return 0
        val diff = abs(wanted - candidate)
        return if (diff > MAX_DURATION_DIFF_SECONDS) null else MAX_DURATION_DIFF_SECONDS * 4 - diff
    }

    /** [normalizeText] and without accents, so "Beyoncé" is "beyonce". */
    private fun fold(text: String): String =
        normalizeText(DIACRITICS.replace(Normalizer.normalize(text, Normalizer.Form.NFD), ""))
}
