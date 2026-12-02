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

import kotlin.math.pow

/**
 * What one user listens to, worked out from their own listens and nothing else. Nothing of other
 * users goes in, and radio is no listen: the app leaves it out before it gets here.
 *
 * A listen counts for how much of the song was played, and for less the older it is: it loses half
 * its weight every [DEFAULT_HALF_LIFE_DAYS] days. A skipped song doesn't count.
 */
class TasteProfile private constructor(
    private val artistWeights: Map<String, Double>,
    private val heardKeys: Set<String>,
    val listenCount: Int,
) {

    private val maxWeight = artistWeights.values.maxOrNull() ?: 0.0

    /** Whether there is anything to go by. */
    val isEmpty: Boolean
        get() = artistWeights.isEmpty()

    /** 0 for an artist never listened to, 1 for the one listened to the most. */
    fun affinity(track: Track): Double {
        if (maxWeight <= 0.0) return 0.0
        val best = track.artistKeys.maxOfOrNull { artistWeights[it] ?: 0.0 } ?: 0.0
        return best / maxWeight
    }

    fun knowsArtist(track: Track): Boolean = track.artistKeys.any { it in artistWeights }

    fun knowsTrack(track: Track): Boolean = track.key in heardKeys

    /** Normalised names of the artists listened to the most, the most first. */
    fun topArtists(limit: Int): List<String> =
        artistWeights.entries
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenBy { it.key })
            .take(limit)
            .map { it.key }

    companion object {

        const val DEFAULT_HALF_LIFE_DAYS = 30.0

        /** Share of a song that has to be played to count as a listen. */
        const val SKIP_THRESHOLD = 0.15

        private const val FALLBACK_LENGTH_SECONDS = 180
        private const val DAY_MILLIS = 86_400_000.0

        /** How much the listen counts, 0 for a skip. */
        internal fun weightOf(listen: Listen, nowMillis: Long, halfLifeDays: Double): Double {
            val length = listen.track.durationSeconds?.takeIf { it > 0 } ?: FALLBACK_LENGTH_SECONDS
            val completion = (listen.playedSeconds.toDouble() / length).coerceIn(0.0, 1.0)
            if (completion < SKIP_THRESHOLD) return 0.0

            val ageDays = (nowMillis - listen.atMillis).coerceAtLeast(0L) / DAY_MILLIS
            return completion * 0.5.pow(ageDays / halfLifeDays)
        }

        fun from(
            listens: List<Listen>,
            nowMillis: Long,
            halfLifeDays: Double = DEFAULT_HALF_LIFE_DAYS,
        ): TasteProfile {
            require(halfLifeDays > 0.0) { "The half life must be positive" }

            val artists = HashMap<String, Double>()
            val keys = HashSet<String>()
            var counted = 0
            for (listen in listens) {
                val weight = weightOf(listen, nowMillis, halfLifeDays)
                if (weight <= 0.0) continue

                counted++
                keys += listen.track.key
                for (artist in listen.track.artistKeys.distinct())
                    artists[artist] = (artists[artist] ?: 0.0) + weight
            }
            return TasteProfile(artists, keys, counted)
        }
    }
}
