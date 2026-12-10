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

package de.entenmusic.library

import de.entenmusic.playback.PlayableSong
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.playback.SongIds
import kotlinx.coroutines.CancellationException
import me.knighthat.kreate3.database.repository.UserSongRepository
import me.knighthat.kreate3.provider.youtube.YouTubeProvider

/**
 * "Fill up" on the queue page: puts songs like the one that plays at the end of the queue, taken
 * from YouTube Music's radio. Songs the person marked as not liked and songs already in the queue
 * are left out.
 */
class QueueFill(
    private val player: PlayerConnection,
    private val youTube: YouTubeProvider,
    private val store: SongStore,
    private val userSongs: UserSongRepository,
) {

    sealed interface Result {
        data class Added(val count: Int) : Result
        /** The radio had nothing new for this song. */
        data object Nothing : Result
        /** No YouTube song to take the radio of: the queue holds only songs of other sources. */
        data object NoSeed : Result
        data class Failed(val reason: String?) : Result
    }

    suspend fun fill(): Result {
        val queue = player.fullQueue()
        val current = player.state.value.queueIndex
        // The song that plays, else the closest YouTube song before it
        val seed = queue.getOrNull(current)?.takeIf { SongIds.isYouTube(it.id) }?.id
            ?: queue.take(current + 1).lastOrNull { SongIds.isYouTube(it.id) }?.id
            ?: return Result.NoSeed
        return try {
            val inQueue = queue.mapTo(HashSet()) { it.id }
            val disliked = userSongs.listDislikedIds()
            val songs = youTube.radio(seed).items.map { it.song }
                .filter { it.song.id !in inQueue && it.song.id !in disliked }
                .take(MAX_ADDED)
            if (songs.isEmpty()) return Result.Nothing
            songs.forEach { runCatching { store.store(it) } }
            songs.forEach {
                player.addToQueue(
                    PlayableSong(
                        id = it.song.id,
                        title = it.song.name ?: it.song.id,
                        artists = it.artists.mapNotNull { artist -> artist.name },
                        artwork = it.song.thumbnail ?: it.album?.thumbnail,
                    )
                )
            }
            Result.Added(songs.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    private companion object {
        const val MAX_ADDED = 25
    }
}
