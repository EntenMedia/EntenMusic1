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
package de.entenmusic.radio

import java.net.URI

/** A station read from a list, before it is stored. */
data class ParsedStation(val name: String, val url: String, val favicon: String? = null)

/**
 * Reads station lists: M3U / M3U8 (`#EXTINF:-1,Name` above each address, or bare addresses) and
 * PLS (`File1=…`, `Title1=…`). Only http and https addresses are taken, anything else (local
 * files, other schemes) is left out, and an address that comes twice is kept once. Nothing here
 * opens a connection.
 */
object StationListParser {

    fun parse(text: String): List<ParsedStation> {
        val lines = text.lineSequence().map { it.trim().removePrefix("\uFEFF") }.filter { it.isNotEmpty() }.toList()
        val found = if (lines.any { it.equals("[playlist]", ignoreCase = true) })
            parsePls(lines)
        else
            parseM3u(lines)
        return found.distinctBy { it.url }
    }

    private fun parseM3u(lines: List<String>): List<ParsedStation> {
        val stations = mutableListOf<ParsedStation>()
        var pendingName: String? = null
        for (line in lines) {
            when {
                line.startsWith("#EXTINF", ignoreCase = true) ->
                    pendingName = line.substringAfter(',', "").trim().takeIf { it.isNotEmpty() }

                line.startsWith("#") -> Unit
                else -> {
                    if (isWebAddress(line)) stations += ParsedStation(pendingName ?: hostOf(line), line)
                    pendingName = null
                }
            }
        }
        return stations
    }

    private fun parsePls(lines: List<String>): List<ParsedStation> {
        val files = sortedMapOf<Int, String>()
        val titles = mutableMapOf<Int, String>()
        for (line in lines) {
            val key = line.substringBefore('=', "").trim().lowercase()
            val value = line.substringAfter('=', "").trim()
            val number = key.filter { it.isDigit() }.toIntOrNull() ?: continue
            when {
                key.startsWith("file") -> files[number] = value
                key.startsWith("title") -> titles[number] = value
            }
        }
        return files.mapNotNull { (number, url) ->
            if (!isWebAddress(url)) null
            else ParsedStation(titles[number]?.takeIf { it.isNotEmpty() } ?: hostOf(url), url)
        }
    }

    /**
     * Whether [text] is an HLS playlist, a stream and not a list of stations: it carries tags only
     * HLS has. Such an address is one station, the player reads it (see `isHlsAddress`).
     */
    fun isHlsPlaylist(text: String): Boolean =
        text.lineSequence().any { line ->
            val tag = line.trim()
            HLS_TAGS.any { tag.startsWith(it) }
        }

    /** Whether [url] points at an HLS playlist by its name (`….m3u8`, a query is ignored). */
    fun isHlsAddress(url: String): Boolean =
        try {
            URI(url).path.orEmpty().endsWith(".m3u8", ignoreCase = true)
        } catch (_: Exception) {
            false
        }

    private val HLS_TAGS = listOf("#EXT-X-TARGETDURATION", "#EXT-X-STREAM-INF", "#EXT-X-MEDIA-SEQUENCE", "#EXT-X-MEDIA:")

    /** Whether [text] is an http or https address with a host. */
    fun isWebAddress(text: String): Boolean {
        val uri = try {
            URI(text)
        } catch (_: Exception) {
            return false
        }
        return (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
                !uri.host.isNullOrEmpty()
    }

    private fun hostOf(url: String): String =
        try {
            URI(url).host ?: url
        } catch (_: Exception) {
            url
        }
}
