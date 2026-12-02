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

/** A song or an artist with how often it was listened to. */
data class Ranked(val name: String, val plays: Int)

/**
 * The personal statistics of one user, counted from their own listens only: nothing from other
 * users and no ranking against them. A skipped listen does not count as a play. Radio is not in
 * the listens, so it is not in the statistics either.
 *
 * @property plays how many listens counted
 * @property minutes the time listened, in whole minutes
 * @property topSongs the most played songs, a song once whatever its id
 * @property topArtists the most played artists, a song of two artists counts for both
 */
data class ListeningStats(
    val plays: Int,
    val minutes: Int,
    val topSongs: List<Ranked>,
    val topArtists: List<Ranked>,
) {

    companion object {
        val EMPTY = ListeningStats(0, 0, emptyList(), emptyList())

        fun of(listens: List<Listen>, top: Int = 5): ListeningStats {
            val counted = listens.filter { TasteProfile.weightOf(it, it.atMillis, 1.0) > 0.0 }
            if (counted.isEmpty()) return EMPTY

            val songs = LinkedHashMap<String, Pair<Track, Int>>()
            val artists = LinkedHashMap<String, Pair<String, Int>>()
            for (listen in counted) {
                songs.merge(listen.track.key, listen.track to 1) { old, _ -> old.first to old.second + 1 }
                // The first spelling seen names the artist, the key makes "ABBA" and "abba" one
                listen.track.artists.distinctBy { normalizeText(it) }.forEach { name ->
                    val key = normalizeText(name)
                    if (key.isNotEmpty()) artists.merge(key, name to 1) { old, _ -> old.first to old.second + 1 }
                }
            }
            return ListeningStats(
                plays = counted.size,
                minutes = counted.sumOf { it.playedSeconds } / 60,
                topSongs = songs.values
                    .sortedWith(compareByDescending<Pair<Track, Int>> { it.second }.thenBy { it.first.id })
                    .take(top)
                    .map { (track, plays) -> Ranked(track.title + " – " + track.artists.joinToString(", "), plays) },
                topArtists = artists.values
                    .sortedWith(compareByDescending<Pair<String, Int>> { it.second }.thenBy { it.first })
                    .take(top)
                    .map { (name, plays) -> Ranked(name, plays) },
            )
        }
    }
}
