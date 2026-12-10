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

package de.entenmusic.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import me.knighthat.kreate3.lyrics.FoundLyrics
import me.knighthat.kreate3.model.LyricsProvider
import me.knighthat.kreate3.model.LyricsSync
import java.io.File
import java.security.MessageDigest

/**
 * Lyrics kept on the device, one small file per song, outside the backups. They come from a file
 * the person imported or from a download that was asked to keep its lyrics.
 */
class LyricsStore(private val directory: File) {

    suspend fun read(songId: String): FoundLyrics? = withContext(Dispatchers.IO) {
        runCatching { decode(File(directory, fileName(songId)).readText()) }.getOrNull()
    }

    suspend fun write(songId: String, lyrics: FoundLyrics) = withContext(Dispatchers.IO) {
        runCatching {
            directory.mkdirs()
            File(directory, fileName(songId)).writeText(encode(lyrics))
        }.isSuccess
    }

    suspend fun delete(songId: String) = withContext(Dispatchers.IO) {
        runCatching { File(directory, fileName(songId)).delete() }
        Unit
    }

    companion object {
        /** The name is made from the id, which may hold characters a file name can't. */
        internal fun fileName(songId: String): String =
            MessageDigest.getInstance("SHA-256").digest(songId.toByteArray())
                .joinToString("") { "%02x".format(it) }.take(40) + ".json"

        internal fun encode(lyrics: FoundLyrics): String = JsonObject(
            mapOf(
                "provider" to JsonPrimitive(lyrics.source.name),
                "sync" to JsonPrimitive(lyrics.sync.name),
                "credit" to (lyrics.credit?.let { JsonPrimitive(it) } ?: JsonNull),
                "text" to JsonPrimitive(lyrics.text),
            ),
        ).toString()

        internal fun decode(text: String): FoundLyrics? {
            val item = Json.parseToJsonElement(text).jsonObject
            val body = item["text"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
            val provider = LyricsProvider.entries.firstOrNull { it.name == item["provider"]?.jsonPrimitive?.contentOrNull }
                ?: LyricsProvider.FILE
            val sync = LyricsSync.entries.firstOrNull { it.name == item["sync"]?.jsonPrimitive?.contentOrNull }
                ?: LyricsSync.NONE
            val credit = (item["credit"] as? JsonPrimitive)?.takeUnless { it is JsonNull }?.contentOrNull
            return FoundLyrics(body, sync, provider, credit)
        }
    }
}
