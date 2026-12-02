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
package de.entenmusic.playback

import de.entenmusic.library.SongStore
import kotlinx.coroutines.CancellationException
import me.knighthat.kreate3.provider.youtube.YouTubeItem
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import me.knighthat.kreate3.provider.youtube.YouTubeSearchFilter

/**
 * "Play … on EntenMusic": what the Assistant or Android Auto asks to play, searched on YouTube
 * Music. The songs found are stored, so their plays reach the history.
 */
class VoiceSearch(
    private val provider: YouTubeProvider,
    private val store: SongStore,
) {

    /** The songs for [query], the best match first, empty when there is none. */
    suspend fun find(query: String): List<PlayableSong> {
        val songs = provider.search(query.trim(), YouTubeSearchFilter.SONGS).items
            .filterIsInstance<YouTubeItem.SongItem>()
            .map { it.song }
            .take(MAX_SONGS)

        return songs.map { remote ->
            try {
                store.store(remote)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // The song still plays, only its play is then missing from the history
            }
            PlayableSong(
                id = remote.song.id,
                title = remote.song.name ?: remote.song.id,
                artists = remote.artists.mapNotNull { it.name },
            )
        }
    }

    private companion object {
        const val MAX_SONGS = 10
    }
}
