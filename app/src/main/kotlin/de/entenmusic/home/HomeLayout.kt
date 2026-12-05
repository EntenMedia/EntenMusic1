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
package de.entenmusic.home

/** The blocks of the home screen the user can put in the order they like. */
enum class HomeSection {
    /** "The Ente recommends": songs by the listening of the user. */
    ENTE,

    /** The genres to pick from, the playlists of the picked one. */
    GENRES,

    /** Playlists for the time of the year. */
    SEASONAL,

    /** The rows of YouTube Music's home page: new releases, quick picks and the like. */
    FEATURED,

    /** The user's own playlists. */
    MINE,
}

/**
 * Which blocks the home screen shows and in what order. No Android types, so the rules can be
 * tested. [order] holds every section once, whatever was saved.
 */
data class HomeLayout(
    val order: List<HomeSection> = DEFAULT_ORDER,
    val hidden: Set<HomeSection> = emptySet(),
) {

    /** The sections to show, in order. */
    val visible: List<HomeSection> get() = order.filter { it !in hidden }

    fun moveUp(section: HomeSection): HomeLayout = move(section, -1)

    fun moveDown(section: HomeSection): HomeLayout = move(section, 1)

    private fun move(section: HomeSection, by: Int): HomeLayout {
        val from = order.indexOf(section)
        val to = from + by
        if (from < 0 || to !in order.indices) return this
        val moved = order.toMutableList()
        moved[from] = moved[to]
        moved[to] = section
        return copy(order = moved)
    }

    fun withHidden(section: HomeSection, hide: Boolean): HomeLayout =
        copy(hidden = if (hide) hidden + section else hidden - section)

    /** For the preferences: the order, then `|`, then the hidden ones. */
    fun encode(): String = order.joinToString(",") { it.name } + "|" + hidden.joinToString(",") { it.name }

    companion object {
        val DEFAULT_ORDER = listOf(
            HomeSection.ENTE, HomeSection.GENRES, HomeSection.FEATURED, HomeSection.SEASONAL, HomeSection.MINE,
        )

        /**
         * What [encode] wrote. Anything unreadable gives the default, a name that is not known any
         * more is dropped and a section that is new is put at the end, so an update never hides one.
         */
        fun decode(text: String?): HomeLayout {
            if (text.isNullOrBlank()) return HomeLayout()
            val parts = text.split("|")
            val saved = parts.getOrNull(0).orEmpty().split(",").mapNotNull(::sectionOf).distinct()
            val order = saved + DEFAULT_ORDER.filter { it !in saved }
            val hidden = parts.getOrNull(1).orEmpty().split(",").mapNotNull(::sectionOf).toSet()
            return HomeLayout(order, hidden)
        }

        private fun sectionOf(name: String): HomeSection? = HomeSection.entries.firstOrNull { it.name == name }
    }
}
