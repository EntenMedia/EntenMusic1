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

/** One listen, for the rules of the smart playlists. */
data class PlayEntry(val songId: String, val atMillis: Long)

/**
 * The rules of the smart playlists, on plain data so they are tested: they only choose song ids,
 * the screen looks the songs up.
 */
object SmartRules {

    /** The songs heard most since [sinceMillis], most played first, the one heard last first among equals. */
    fun mostPlayed(plays: List<PlayEntry>, sinceMillis: Long, limit: Int): List<String> {
        val recent = plays.filter { it.atMillis >= sinceMillis }
        val newest = recent.groupBy { it.songId }.mapValues { (_, list) -> list.maxOf { it.atMillis } }
        return recent.groupingBy { it.songId }.eachCount().entries
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenByDescending { newest[it.key] ?: 0L })
            .map { it.key }
            .take(limit)
    }

    /** The songs heard last, each once, the latest first. */
    fun recent(plays: List<PlayEntry>, limit: Int): List<String> =
        plays.sortedByDescending { it.atMillis }.map { it.songId }.distinct().take(limit)

    /** The [favorites] that were not heard at or after [sinceMillis], in the order given. */
    fun forgotten(favorites: List<String>, plays: List<PlayEntry>, sinceMillis: Long): List<String> {
        val heard = plays.filter { it.atMillis >= sinceMillis }.map { it.songId }.toSet()
        return favorites.filter { it !in heard }
    }
}
