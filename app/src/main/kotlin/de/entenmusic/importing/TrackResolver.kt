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
package de.entenmusic.importing

import de.entenmusic.ai.TrackMatcher
import de.entenmusic.ai.WantedTrack
import de.entenmusic.ai.toTrack
import de.entenmusic.library.SongStore
import kotlinx.coroutines.CancellationException
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.provider.youtube.YouTubeItem
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import me.knighthat.kreate3.provider.youtube.YouTubeSearchFilter

/** What looking up a list of songs came to. [missing] are the ones not found, nothing is guessed. */
data class ResolveResult(val songs: List<RemoteSong>, val missing: List<WantedTrack>)

/**
 * Finds songs by title and artist on YouTube Music, for the charts and the Spotify import. A song
 * is only taken when [TrackMatcher] says it is the same one.
 */
class TrackResolver(
    private val provider: YouTubeProvider,
    private val store: SongStore,
) {

    /** The song for [wanted], stored, `null` when YouTube Music has none that matches. */
    suspend fun resolve(wanted: WantedTrack): RemoteSong? {
        val query = (listOf(wanted.title) + wanted.artists.take(1)).joinToString(" ")
        val found = provider.search(query, YouTubeSearchFilter.SONGS).items
            .filterIsInstance<YouTubeItem.SongItem>()
            .map { it.song }

        val byId = found.associateBy { it.song.id }
        val best = TrackMatcher.best(wanted, found.mapNotNull { it.toTrack() }) ?: return null
        val song = byId[best.id] ?: return null
        store.store(song)
        return song
    }

    /** The songs YouTube Music finds for the free text [query], for a search by hand. */
    suspend fun search(query: String): List<RemoteSong> =
        provider.search(query, YouTubeSearchFilter.SONGS).items
            .filterIsInstance<YouTubeItem.SongItem>()
            .map { it.song }

    /** Stores a song the user picked by hand, so a playlist can hold it. */
    suspend fun adopt(song: RemoteSong) = store.store(song)

    /**
     * Looks the songs up one after the other. A failed lookup (no network, a refused request)
     * counts as not found for that song, the rest goes on, but a cancelled one stops it.
     *
     * @param onProgress called with how many are done and how many there are
     */
    suspend fun resolveAll(
        wanted: List<WantedTrack>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): ResolveResult {
        val songs = mutableListOf<RemoteSong>()
        val missing = mutableListOf<WantedTrack>()
        wanted.forEachIndexed { index, track ->
            val song = try {
                resolve(track)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (song != null) songs += song else missing += track
            onProgress(index + 1, wanted.size)
        }
        return ResolveResult(songs, missing)
    }
}
