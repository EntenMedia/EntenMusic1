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

/**
 * The user's own categories for the playlist overview and which playlist sits in which one. A
 * playlist is in at most one category; names are unique ignoring case and keep their order.
 */
data class PlaylistCategories(
    val names: List<String> = emptyList(),
    val assigned: Map<Long, String> = emptyMap(),
) {

    /** The category with the same name as [name] (ignoring case), if there is one. */
    private fun find(name: String) = names.firstOrNull { it.equals(name.trim(), ignoreCase = true) }

    /** Adds a category; blank names and names that exist already change nothing. */
    fun added(name: String): PlaylistCategories {
        val clean = name.trim().take(MAX_NAME)
        return if (clean.isEmpty() || find(clean) != null) this else copy(names = names + clean)
    }

    /** Takes the category away; its playlists are in none afterwards. */
    fun removed(name: String): PlaylistCategories =
        copy(names = names - name, assigned = assigned.filterValues { it != name })

    /** Gives the category a new name, its playlists go with it; a name that exists already changes nothing. */
    fun renamed(name: String, to: String): PlaylistCategories {
        val clean = to.trim().take(MAX_NAME)
        if (clean.isEmpty() || name !in names || (find(clean) != null && !clean.equals(name, ignoreCase = true))) return this
        return copy(
            names = names.map { if (it == name) clean else it },
            assigned = assigned.mapValues { if (it.value == name) clean else it.value },
        )
    }

    /** Puts the playlist in [name] (a category that exists), or in none when [name] is `null`. */
    fun assign(playlistId: Long, name: String?): PlaylistCategories = when {
        name == null -> copy(assigned = assigned - playlistId)
        name in names -> copy(assigned = assigned + (playlistId to name))
        else -> this
    }

    fun categoryOf(playlistId: Long): String? = assigned[playlistId]

    /** For the preferences: the names, then the assignments as `id:name` lines. */
    fun encode(): Pair<String, Set<String>> =
        names.joinToString(SEPARATOR.toString()) to assigned.map { (id, name) -> "$id:$name" }.toSet()

    companion object {
        const val MAX_NAME = 30
        private const val SEPARATOR = '\u001F'

        /** What [encode] wrote; entries that make no sense (unknown category, no id) are dropped. */
        fun decode(names: String?, assigned: Set<String>?): PlaylistCategories {
            val list = names.orEmpty().split(SEPARATOR).map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            val map = assigned.orEmpty().mapNotNull { entry ->
                val id = entry.substringBefore(':').toLongOrNull() ?: return@mapNotNull null
                val name = entry.substringAfter(':', "")
                if (name in list) id to name else null
            }.toMap()
            return PlaylistCategories(list, map)
        }
    }
}
