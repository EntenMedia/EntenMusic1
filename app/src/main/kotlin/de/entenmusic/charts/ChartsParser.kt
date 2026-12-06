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

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** One place of a chart. */
data class ChartEntry(val rank: Int, val title: String, val artist: String, val artwork: String? = null)

/**
 * Reads the answer of Apple's free chart feed (`feed.results`, each with `name` and `artistName`).
 * Entries without a title or an artist are left out, an answer that is not that feed gives an
 * empty chart, never a crash.
 */
object ChartsParser {

    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): List<ChartEntry> {
        val results = try {
            json.parseToJsonElement(text).jsonObject["feed"]?.jsonObject?.get("results")?.jsonArray
        } catch (_: Exception) {
            null
        } ?: return emptyList()

        return results.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val title = item.text("name") ?: return@mapNotNull null
            val artist = item.text("artistName") ?: return@mapNotNull null
            // The feed gives a 100 px cover, a larger one of the same file is sharper in the list
            val artwork = item.text("artworkUrl100")?.replace("100x100bb", "200x200bb")
            Triple(title, artist, artwork)
        }.mapIndexed { index, (title, artist, artwork) -> ChartEntry(index + 1, title, artist, artwork) }
    }

    private fun JsonObject.text(key: String): String? =
        this[key]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }
}
