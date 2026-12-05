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

import de.entenmusic.ai.WantedTrack
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull

/** A playlist read from a file, before its songs are looked up. */
data class ImportedPlaylist(val name: String, val tracks: List<WantedTrack>)

/**
 * Reads playlists of other services from the files the user has: Spotify's own data export
 * (`Playlist1.json`: `playlists[].items[].track.trackName / artistName`), the answer of Spotify's
 * web API (`items[].track.name / artists[].name`) and CSV lists such as Exportify's (columns for the
 * track name, the artists and the duration). Only title, artists and length are read, a track
 * without a title or an artist (a local file, a removed song) is left out. Nothing is guessed from
 * other fields, and nothing here contacts Spotify.
 */
object PlaylistFileParser {

    private const val BYTE_ORDER_MARK = 0xFEFF

    private val json = Json { ignoreUnknownKeys = true }

    /** @param fileName names a CSV's playlist, a JSON file carries its own names */
    fun parse(text: String, fileName: String): List<ImportedPlaylist> {
        val trimmed = text.trim().trimStart { it.code == BYTE_ORDER_MARK }.trim()
        val playlists = if (trimmed.startsWith("{") || trimmed.startsWith("["))
            parseJson(trimmed, fileName)
        else
            parseCsv(trimmed, fileName)
        return playlists.filter { it.tracks.isNotEmpty() }
    }

    // ---- JSON ----

    private fun parseJson(text: String, fileName: String): List<ImportedPlaylist> {
        val root = try {
            json.parseToJsonElement(text)
        } catch (_: Exception) {
            return emptyList()
        }
        val base = fileName.substringBeforeLast('.')

        // The data export: {"playlists": [{"name": ..., "items": [...]}, ...]}
        val list = (root as? JsonObject)?.get("playlists") as? JsonArray
        if (list != null) return list.mapIndexedNotNull { index, element ->
            val playlist = element as? JsonObject ?: return@mapIndexedNotNull null
            ImportedPlaylist(
                playlist.text("name") ?: "$base ${index + 1}",
                tracksOf(playlist["items"] ?: playlist["tracks"]),
            )
        }

        // One playlist: the web API's {"name": ..., "items"/"tracks": ...} or a bare list of tracks
        if (root is JsonObject) {
            val tracks = root["items"] ?: root["tracks"]
            return listOf(ImportedPlaylist(root.text("name") ?: base, tracksOf(tracks)))
        }
        return listOf(ImportedPlaylist(base, tracksOf(root)))
    }

    private fun tracksOf(element: JsonElement?): List<WantedTrack> {
        // The web API nests the list once more: {"tracks": {"items": [...]}}
        val array = when (element) {
            is JsonArray -> element
            is JsonObject -> element["items"] as? JsonArray
            else -> null
        } ?: return emptyList()
        return array.mapNotNull { trackOf(it as? JsonObject ?: return@mapNotNull null) }
    }

    private fun trackOf(item: JsonObject): WantedTrack? {
        val track = item["track"] as? JsonObject ?: item
        val title = track.text("trackName") ?: track.text("name") ?: return null

        val artists = buildList {
            track.text("artistName")?.let { add(it) }
            (track["artists"] as? JsonArray)?.forEach { artist ->
                (artist as? JsonObject)?.text("name")?.let { add(it) }
            }
        }.distinct()
        if (artists.isEmpty()) return null

        val millis = (track["duration_ms"] as? JsonPrimitive)?.longOrNull
        return WantedTrack(title, artists, millis?.let { (it / 1000).toInt() })
    }

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull?.trim()?.takeIf { it.isNotEmpty() }

    // ---- CSV ----

    private val TITLE_COLUMNS = listOf(
        "track name", "trackname", "track title", "song name", "songname", "title", "titel", "name", "song", "track", "lied",
    )
    private val ARTIST_COLUMNS = listOf(
        "artist name(s)", "artist names", "artist name", "artistname", "artist(s)", "artists", "artist",
        "interpret", "interpreten", "künstler", "kuenstler", "kuenstler(in)", "performer",
    )
    private val DURATION_COLUMNS = listOf("duration (ms)", "duration_ms", "duration ms")

    private fun parseCsv(text: String, fileName: String): List<ImportedPlaylist> {
        val delimiter = delimiterOf(text)
        val rows = readCsv(text, delimiter)
        val header = rows.firstOrNull()?.map { it.trim().lowercase() } ?: return emptyList()

        val title = TITLE_COLUMNS.firstNotNullOfOrNull { header.indexOf(it).takeIf { i -> i >= 0 } }
        val artist = ARTIST_COLUMNS.firstNotNullOfOrNull { header.indexOf(it).takeIf { i -> i >= 0 } }
        val duration = DURATION_COLUMNS.firstNotNullOfOrNull { header.indexOf(it).takeIf { i -> i >= 0 } }
        // A list without a heading line of known names: title in the first column, artist in the
        // second, like "Titel;Interpret" lists made by hand. A line that has no two columns is left out
        val headed = title != null && artist != null
        val titleAt = title ?: 0
        val artistAt = artist ?: 1
        if (!headed && rows.none { it.size >= 2 }) return emptyList()

        val tracks = (if (headed) rows.drop(1) else rows).mapNotNull { row ->
            val name = row.getOrNull(titleAt)?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            // Exportify separates several artists by ";", a file split at ";" uses ","
            val artists = row.getOrNull(artistAt).orEmpty()
                .split(if (delimiter == ',') ';' else ',')
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (artists.isEmpty()) return@mapNotNull null
            val seconds = duration?.takeIf { headed }?.let { row.getOrNull(it)?.trim()?.toLongOrNull() }?.let { (it / 1000).toInt() }
            WantedTrack(name, artists, seconds)
        }
        return listOf(ImportedPlaylist(fileName.substringBeforeLast('.'), tracks))
    }

    /** The header line decides: more semicolons than commas means a semicolon file. */
    internal fun delimiterOf(text: String): Char {
        val header = text.lineSequence().firstOrNull().orEmpty()
        return if (header.count { it == ';' } > header.count { it == ',' }) ';' else ','
    }

    /** Rows of a CSV with quoted fields (`"a, b"`, `""` for a quote, line breaks inside quotes). */
    internal fun readCsv(text: String, delimiter: Char = delimiterOf(text)): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            when {
                quoted && c == '"' && text.getOrNull(i + 1) == '"' -> {
                    field.append('"')
                    i++
                }

                c == '"' -> quoted = !quoted
                !quoted && c == delimiter -> {
                    row += field.toString()
                    field.clear()
                }

                !quoted && (c == '\n' || c == '\r') -> {
                    if (c == '\r' && text.getOrNull(i + 1) == '\n') i++
                    row += field.toString()
                    field.clear()
                    if (row.any { it.isNotEmpty() }) rows += row
                    row = mutableListOf()
                }

                else -> field.append(c)
            }
            i++
        }
        row += field.toString()
        if (row.any { it.isNotEmpty() }) rows += row
        return rows
    }
}
