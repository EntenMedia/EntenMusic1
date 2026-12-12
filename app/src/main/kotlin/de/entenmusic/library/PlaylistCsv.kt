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

import me.knighthat.kreate3.model.Origin

/**
 * A playlist as a CSV file for a spreadsheet or another app: a header line, then one line per song
 * with the position, title, artists, length, YouTube id and link. The separator is a comma, a
 * field with a comma, quote or line break is put in quotes (RFC 4180), lines end with CRLF.
 */
internal fun playlistCsv(entries: List<PlaylistEntry>): String {
    val lines = ArrayList<String>(entries.size + 1)
    lines += listOf("Nr", "Titel", "Interpreten", "Dauer", "Video-ID", "Link").joinToString(",")
    entries.forEachIndexed { index, entry ->
        val seconds = entry.song.duration?.inWholeSeconds
        // Only a YouTube song has an id that means something outside of this app
        val youtube = entry.song.origin == Origin.YOUTUBE
        lines += listOf(
            (index + 1).toString(),
            entry.song.name.orEmpty(),
            entry.artists.joinToString(", "),
            if (seconds == null) "" else "%d:%02d".format(seconds / 60, seconds % 60),
            if (youtube) entry.song.id else "",
            if (youtube) "https://music.youtube.com/watch?v=${entry.song.id}" else "",
        ).joinToString(",") { csvField(it) }
    }
    return lines.joinToString("\r\n", postfix = "\r\n")
}

internal fun csvField(value: String): String {
    // A leading = + - @ would be run as a formula by spreadsheets, a quote in front keeps it text
    val safe = if (value.firstOrNull() in FORMULA_STARTS) "'$value" else value
    return if (safe.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) "\"" + safe.replace("\"", "\"\"") + "\"" else safe
}

private val FORMULA_STARTS = setOf('=', '+', '-', '@')

/** A file name for the playlist: letters, digits and a few signs, nothing the file system dislikes. */
internal fun playlistCsvName(playlistName: String): String =
    playlistName.replace(Regex("[^\\p{L}\\p{N} ._·-]"), "_").trim().ifEmpty { "Playlist" } + ".csv"
