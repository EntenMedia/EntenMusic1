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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/** One song of a saved queue, only what the player needs to show it and to ask for its stream again. */
data class SavedSong(
    val id: String,
    val uri: String,
    val mimeType: String?,
    val title: String?,
    val artist: String?,
    val artwork: String?,
)

/**
 * The queue as it was left: the songs, the one that was current, the place in it and the shuffle.
 * It holds addresses of the app's own songs and public stations only, never a stream address (those
 * expire) and never anything about the account.
 */
data class SavedQueue(
    val songs: List<SavedSong>,
    val index: Int,
    val positionMs: Long,
    val shuffle: Boolean,
) {
    companion object {
        /** More songs than this are not kept, the ones around the current song are. */
        const val MAX_SONGS = 500
    }
}

/** Reads and writes [SavedQueue] as text. A file that cannot be read gives no queue, never an error. */
object SavedQueueCodec {

    private const val VERSION = 1

    fun encode(queue: SavedQueue): String = JsonObject(
        mapOf(
            "version" to JsonPrimitive(VERSION),
            "index" to JsonPrimitive(queue.index),
            "position" to JsonPrimitive(queue.positionMs),
            "shuffle" to JsonPrimitive(queue.shuffle),
            "songs" to JsonArray(queue.songs.map { it.toJson() }),
        ),
    ).toString()

    fun decode(text: String): SavedQueue? = try {
        val root = Json.parseToJsonElement(text).jsonObject
        if (root["version"]?.jsonPrimitive?.longOrNull != VERSION.toLong()) {
            null
        } else {
            val songs = root["songs"]?.jsonArray.orEmpty().mapNotNull { it.toSong() }.take(SavedQueue.MAX_SONGS)
            if (songs.isEmpty()) {
                null
            } else {
                SavedQueue(
                    songs = songs,
                    index = (root["index"]?.jsonPrimitive?.longOrNull ?: 0L).toInt().coerceIn(songs.indices),
                    positionMs = (root["position"]?.jsonPrimitive?.longOrNull ?: 0L).coerceAtLeast(0L),
                    shuffle = root["shuffle"]?.jsonPrimitive?.booleanOrNull ?: false,
                )
            }
        }
    } catch (_: Exception) {
        null
    }

    private fun SavedSong.toJson() = JsonObject(
        mapOf(
            "id" to JsonPrimitive(id),
            "uri" to JsonPrimitive(uri),
            "mime" to (mimeType?.let { JsonPrimitive(it) } ?: JsonNull),
            "title" to (title?.let { JsonPrimitive(it) } ?: JsonNull),
            "artist" to (artist?.let { JsonPrimitive(it) } ?: JsonNull),
            "artwork" to (artwork?.let { JsonPrimitive(it) } ?: JsonNull),
        ),
    )

    private fun kotlinx.serialization.json.JsonElement.toSong(): SavedSong? {
        val item = this as? JsonObject ?: return null
        fun text(name: String) = (item[name] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull
        val id = text("id")?.takeIf { it.isNotEmpty() } ?: return null
        val uri = text("uri")?.takeIf { it.isNotEmpty() } ?: return null
        return SavedSong(id, uri, text("mime"), text("title"), text("artist"), text("artwork"))
    }

    /**
     * The part of a queue worth keeping: at most [SavedQueue.MAX_SONGS] songs, the current one
     * inside them. [index] and the songs are those of the player.
     */
    fun trimmed(songs: List<SavedSong>, index: Int, positionMs: Long, shuffle: Boolean): SavedQueue? {
        if (songs.isEmpty()) return null
        val current = index.coerceIn(songs.indices)
        val start = if (songs.size <= SavedQueue.MAX_SONGS) 0 else
            (current - SavedQueue.MAX_SONGS / 2).coerceIn(0, songs.size - SavedQueue.MAX_SONGS)
        val kept = songs.subList(start, minOf(songs.size, start + SavedQueue.MAX_SONGS))
        return SavedQueue(kept, current - start, positionMs, shuffle)
    }
}
