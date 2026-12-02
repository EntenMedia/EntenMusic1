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

internal const val DAY = 86_400_000L

internal fun track(id: String, title: String = "Song $id", artist: String = "Artist $id") =
    Track(id, title, listOf(artist), durationSeconds = 200)

/** A full listen. */
internal fun listen(track: Track, atMillis: Long, playedSeconds: Int = 200) =
    Listen(track, atMillis, playedSeconds)

internal class FakeSource(
    private val similar: Map<String, List<Track>> = emptyMap(),
    private val byArtist: Map<String, List<Track>> = emptyMap(),
    private val failFor: Set<String> = emptySet(),
) : CandidateSource {

    override suspend fun similarTo(seed: Track, limit: Int): List<Track> {
        if (seed.id in failFor) error("The source is down")
        return similar[seed.id].orEmpty().take(limit)
    }

    override suspend fun byArtist(artistName: String, limit: Int): List<Track> =
        byArtist[artistName].orEmpty().take(limit)
}
