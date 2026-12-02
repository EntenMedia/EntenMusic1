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
 * Where songs to recommend come from. The AI never makes one up, it only picks among what a source
 * returns. The app's source asks YouTube Music, see `YouTubeCandidateSource`. A failing call
 * throws, the callers carry on without it.
 */
interface CandidateSource {

    /** Songs that fit [seed], the best first. */
    suspend fun similarTo(seed: Track, limit: Int): List<Track>

    /** Songs of the artist, the best known first. */
    suspend fun byArtist(artistName: String, limit: Int): List<Track>
}

/**
 * A song a source offered.
 *
 * @property relevance 0 to 1, from its place in the source's list
 */
data class Candidate(val track: Track, val relevance: Double)
