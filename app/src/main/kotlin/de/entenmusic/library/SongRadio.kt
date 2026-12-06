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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.provider.youtube.YouTubeProvider

/**
 * The radio of a song, as YouTube Music and Spotify know it: not a web radio station but an endless
 * playlist of songs like the one it starts from. YouTube hands them out about 25 at a time, so the
 * radio asks for the next batch when the queue runs low and adds it, until the user plays
 * something else.
 */
class SongRadio(
    private val player: PlayerConnection,
    private val youTube: YouTubeProvider,
    private val store: SongStore,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var seed: String? = null
    private var continuation: String? = null
    private var loading = false
    private val queued = HashSet<String>()
    private var reached = false

    init {
        scope.launch {
            player.state
                .map { Triple(it.mediaId, it.queueIndex, it.queueSize) }
                .distinctUntilChanged()
                .collect { (mediaId, index, size) -> onPlayer(mediaId, index, size) }
        }
    }

    /**
     * Starts the radio of [songId]: plays the first batch, the queue grows on its own.
     *
     * @return `false` when YouTube Music gave no songs
     */
    suspend fun start(songId: String): Boolean {
        val page = youTube.radio(songId)
        val songs = page.items.map { it.song }
        if (songs.isEmpty()) return false
        synchronized(this) {
            seed = songId
            continuation = page.continuation
            queued.clear()
            queued += songs.map { it.song.id }
            reached = false
            loading = false
        }
        songs.forEach { runCatching { store.store(it) } }
        player.play(songs.map { it.toPlayable() }, 0)
        return true
    }

    private fun onPlayer(mediaId: String?, index: Int, size: Int) {
        val current = synchronized(this) {
            if (seed == null) return
            // The old song may still show for a moment after the radio started
            if (!reached) {
                if (mediaId in queued) reached = true
                return@synchronized null
            }
            // Another song than the radio's own: the user went elsewhere
            if (mediaId != null && mediaId !in queued) {
                seed = null
                return
            }
            if (loading || continuation == null || size - index > LOW_WATER) return
            loading = true
            seed to continuation
        } ?: return
        val (songId, token) = current
        scope.launch { more(songId!!, token!!) }
    }

    private suspend fun more(songId: String, token: String) {
        try {
            val page = youTube.radio(songId, token)
            val fresh = synchronized(this) {
                if (seed != songId) return
                continuation = page.continuation
                page.items.map { it.song }.filter { queued.add(it.song.id) }
            }
            fresh.forEach { runCatching { store.store(it) } }
            fresh.forEach { player.addToQueue(it.toPlayable()) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // The next batch is tried again when the queue is still low at the next change
        } finally {
            synchronized(this) { loading = false }
        }
    }

    private fun RemoteSong.toPlayable() = PlayableSong(
        id = song.id,
        title = song.name ?: song.id,
        artists = artists.mapNotNull { it.name },
        artwork = song.thumbnail ?: album?.thumbnail,
    )

    private companion object {
        const val LOW_WATER = 5
    }
}
