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

/**
 * "Recommended for you": songs that fit what the user listens to lately. The seeds are the songs
 * played the most in the last [RECENT_DAYS] days, the candidates come from [source], and the
 * [Recommender] picks by the user's [SimilarityLevel]. Without any listens there is nothing to
 * start from and the result is empty with `basedOnHistory = false`, nothing is made up.
 */
class Discoverer(
    private val source: CandidateSource,
    private val recommender: Recommender = Recommender(),
) {

    /**
     * @param history every listen of the user, what they know already
     * @param nowMillis the time of now, listens older than [RECENT_DAYS] days are no seeds
     */
    suspend fun discover(
        history: List<Listen>,
        nowMillis: Long,
        level: SimilarityLevel,
        count: Int = DEFAULT_COUNT,
        rejectedIds: Set<String> = emptySet(),
    ): Recommendation {
        val profile = TasteProfile.from(history, nowMillis)
        val recent = history.filter { it.atMillis >= nowMillis - RECENT_DAYS * DAY_MILLIS }
        val seeds = AutoPlaylistBuilder(source, recommender)
            .own(AutoPeriod.MONTH, recent).tracks.take(SEEDS)
        // Songs of a quiet month still have a favourite: the older history seeds instead
            .ifEmpty { AutoPlaylistBuilder(source, recommender).own(AutoPeriod.YEAR, history).tracks.take(SEEDS) }
        if (seeds.isEmpty()) return Recommendation(emptyList(), count, basedOnHistory = false)

        val candidates = ArrayList<Candidate>()
        var failed = 0
        for (seed in seeds) {
            val tracks = try {
                source.similarTo(seed, PER_SEED)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                failed++
                continue
            }
            tracks.forEachIndexed { index, track ->
                candidates += Candidate(track, 1.0 - index.toDouble() / tracks.size.coerceAtLeast(1))
            }
        }
        return recommender.recommend(
            profile = profile,
            level = level,
            candidates = candidates,
            count = count,
            // The seeds are what the user plays, not what is recommended
            exclude = seeds,
            rejectedIds = rejectedIds,
            seeds = seeds,
            failedSources = failed,
        )
    }

    companion object {
        const val DEFAULT_COUNT = 20
        const val RECENT_DAYS = 30
        private const val SEEDS = 5
        private const val PER_SEED = 25
        private const val DAY_MILLIS = 86_400_000L
    }
}
