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
package de.entenmusic.charts

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.OkHttpClient
import okhttp3.Request
import java.time.Instant
import java.time.OffsetDateTime
import kotlin.time.Duration.Companion.days

/** A chart of one genre and when the feed says it was made, `null` when it doesn't say. */
data class GenreChart(val updated: Instant?, val entries: List<ChartEntry>)

/**
 * The genre charts of Apple's older chart feed (`topsongs` with a `genre` number). It needs no
 * account. Whether the feed still answers and is kept up to date could not be checked from the
 * development environment, so every answer is tested before it is used: an answer that is not that
 * feed, is empty or is older than [MAX_AGE_DAYS] days gives `null`, and the caller falls back to
 * something else and says so. Only genres with a number Apple is known to use are listed.
 */
class GenreChartFeed(private val http: OkHttpClient, private val now: () -> Instant = Instant::now) {

    /** The chart of [genre] (the label of the home screen) in Germany, `null` for any reason it can't be used. */
    suspend fun top(genre: String, limit: Int = 20): GenreChart? {
        val id = genreId(genre) ?: return null
        return topOf(id, limit)
    }

    /** The chart of the genre with Apple's number [id] in Germany, `null` for any reason it can't be used. */
    suspend fun topOf(id: Int, limit: Int): GenreChart? {
        return try {
            val text = withContext(Dispatchers.IO) {
                val request = Request.Builder().url(urlOf(id, limit)).build()
                http.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    response.body.string()
                }
            } ?: return null
            parse(text, now())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    internal fun urlOf(id: Int, limit: Int) = "https://itunes.apple.com/de/rss/topsongs/limit=$limit/genre=$id/json"

    companion object {
        const val MAX_AGE_DAYS = 14

        /** Apple's genre numbers for the labels of the home screen; labels not in the list have no chart here. */
        private val IDS = mapOf(
            "Pop" to 14, "Rock" to 21, "Hip-Hop" to 18, "Deutschrap" to 18, "Dance" to 17, "Elektronik" to 7,
            "Metal" to 1153, "Indie" to 20, "Jazz" to 11, "Klassik" to 5, "Blues" to 2, "Country" to 6,
            "R&B" to 15, "Soul" to 15, "Reggae" to 24, "Latin" to 12, "K-Pop" to 51,
        )

        fun genreId(label: String): Int? = IDS[label]

        private val json = Json { ignoreUnknownKeys = true }

        /** Reads the answer; `null` if it is not a chart of that feed, has no entries or is too old. */
        fun parse(text: String, now: Instant): GenreChart? {
            val feed = try {
                json.parseToJsonElement(text).jsonObject["feed"]?.jsonObject
            } catch (_: Exception) {
                null
            } ?: return null
            val updated = (feed["updated"] as? JsonObject)?.label()?.let {
                runCatching { OffsetDateTime.parse(it).toInstant() }.getOrNull()
            }
            if (updated != null && updated.isBefore(now.minusMillis(MAX_AGE_DAYS.days.inWholeMilliseconds))) return null

            // One entry comes as an object, several as a list
            val raw = feed["entry"]
            val items: List<JsonElement> = when (raw) {
                is JsonArray -> raw
                is JsonObject -> listOf(raw)
                else -> emptyList()
            }
            val entries = items.mapNotNull { element ->
                val item = element as? JsonObject ?: return@mapNotNull null
                val title = (item["im:name"] as? JsonObject)?.label() ?: return@mapNotNull null
                val artist = (item["im:artist"] as? JsonObject)?.label() ?: return@mapNotNull null
                title to artist
            }.mapIndexed { index, (title, artist) -> ChartEntry(index + 1, title, artist) }
            return entries.takeIf { it.isNotEmpty() }?.let { GenreChart(updated, it) }
        }

        private fun JsonObject.label(): String? =
            this["label"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
    }
}
