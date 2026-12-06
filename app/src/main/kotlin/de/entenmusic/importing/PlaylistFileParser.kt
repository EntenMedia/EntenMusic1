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

/** A playlist read from a file, before its songs are looked up. */
data class ImportedPlaylist(val name: String, val tracks: List<WantedTrack>)

/**
 * Reads playlists from CSV files: a list with a heading line that names the columns for the title,
 * the artists and optionally the length (in English or German), or a list without one with the
 * title in the first and the artist in the second column. Only title, artists and length are read,
 * a line without a title or an artist is left out. Nothing is guessed from other columns.
 */
object PlaylistFileParser {

    private const val BYTE_ORDER_MARK = 0xFEFF

    /** @param fileName names the playlist, without its ending */
    fun parse(text: String, fileName: String): List<ImportedPlaylist> {
        val trimmed = text.trim().trimStart { it.code == BYTE_ORDER_MARK }.trim()
        // Only CSV is read, a file that is JSON is not a list
        if (trimmed.startsWith("{") || trimmed.startsWith("[")) return emptyList()
        return parseCsv(trimmed, fileName).filter { it.tracks.isNotEmpty() }
    }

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
