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

import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Keeps the queue of [player] in [file] while it plays and puts it back when the service starts
 * with an empty player. It is saved a moment after every change, and every [SAVE_EVERY_MS] while a
 * song plays, so a place in a song survives the app being closed or the phone restarting. Nothing
 * is written while [enabled] says no, and the file is removed then.
 *
 * A restored queue is only loaded, not prepared: nothing is asked of YouTube until the person
 * presses play.
 */
internal class QueuePersistence(
    private val player: Player,
    private val file: File,
    private val scope: CoroutineScope,
    private val enabled: () -> Boolean,
) : Player.Listener {

    private var pending: Job? = null
    private var ticking: Job? = null

    fun start() {
        player.addListener(this)
    }

    /** Puts the saved queue back when the player has none, the file is read away from the main thread. */
    fun restore(onRestored: () -> Unit = {}) {
        if (!enabled()) return
        scope.launch {
            val saved = withContext(Dispatchers.IO) { runCatching { file.readText() }.getOrNull() }
                ?.let(SavedQueueCodec::decode) ?: return@launch
            // Something may have been started while the file was read, that one wins
            if (player.mediaItemCount != 0) return@launch
            player.setMediaItems(saved.songs.map { it.toMediaItem() }, saved.index, saved.positionMs)
            player.shuffleModeEnabled = saved.shuffle
            onRestored()
        }
    }

    /**
     * Saves at once, for when the service ends, on the calling thread so nothing is cancelled with
     * the scope. An empty player writes nothing, the queue may not have been put back yet.
     */
    fun saveNow() {
        pending?.cancel()
        ticking?.cancel()
        val queue = snapshot() ?: return
        runCatching { file.writeText(SavedQueueCodec.encode(queue)) }
    }

    fun stop() {
        pending?.cancel()
        ticking?.cancel()
        player.removeListener(this)
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
            ) || (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && !player.isPlaying)
        ) {
            saveSoon()
        }
        if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
            ticking?.cancel()
            if (player.isPlaying) {
                ticking = scope.launch {
                    while (true) {
                        delay(SAVE_EVERY_MS)
                        write(snapshot())
                    }
                }
            }
        }
    }

    private fun saveSoon() {
        pending?.cancel()
        pending = scope.launch {
            delay(SAVE_DELAY_MS)
            write(snapshot())
        }
    }

    /** Taken on the main thread, the player is not safe to read elsewhere. */
    private fun snapshot(): SavedQueue? {
        if (!enabled()) return null
        val songs = ArrayList<SavedSong>(player.mediaItemCount)
        var index = player.currentMediaItemIndex
        var shift = 0
        for (i in 0 until player.mediaItemCount) {
            val saved = player.getMediaItemAt(i).toSavedSong()
            if (saved != null) songs += saved else if (i < player.currentMediaItemIndex) shift++
        }
        index -= shift
        // The current item is something that is not kept (an alarm tone): nothing worth restoring
        val current = player.currentMediaItem?.toSavedSong() ?: return null
        if (songs.none { it.id == current.id }) return null
        return SavedQueueCodec.trimmed(songs, index, player.currentPosition, player.shuffleModeEnabled)
    }

    private fun write(queue: SavedQueue?) {
        val text = queue?.let(SavedQueueCodec::encode)
        scope.launch(Dispatchers.IO) {
            runCatching {
                if (text == null) file.delete() else file.writeText(text)
            }
        }
    }

    private companion object {
        const val SAVE_DELAY_MS = 1_500L
        const val SAVE_EVERY_MS = 10_000L
    }
}

private fun MediaItem.toSavedSong(): SavedSong? {
    val address = localConfiguration?.uri ?: return null
    // Only the app's own songs and stations, not a ringtone or a file of another app
    if (address.scheme != SCHEME && address.scheme != "https" && address.scheme != "http") return null
    return SavedSong(
        id = mediaId,
        uri = address.toString(),
        mimeType = localConfiguration?.mimeType,
        title = mediaMetadata.title?.toString(),
        artist = mediaMetadata.artist?.toString(),
        artwork = mediaMetadata.artworkUri?.toString(),
    )
}

private fun SavedSong.toMediaItem(): MediaItem = MediaItem.Builder()
    .setMediaId(id)
    .setUri(uri.toUri())
    .setMimeType(mimeType)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setArtworkUri(artwork?.toUri())
            .build(),
    )
    .build()
