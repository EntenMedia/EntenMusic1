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

/** A season's playlists to look for on YouTube Music: what is shown as the row's title and what is searched. */
data class SeasonalTheme(val title: String, val query: String)

/** Which playlists suit the time of the year, by the calendar month (1 = January). */
object SeasonalThemes {

    fun of(month: Int): List<SeasonalTheme> = when (month) {
        12 -> listOf(
            SeasonalTheme("Weihnachten", "Weihnachtshits"),
            SeasonalTheme("Silvester und Party", "Silvester Party Hits"),
        )
        1 -> listOf(SeasonalTheme("Winter", "Winter Hits"))
        2 -> listOf(SeasonalTheme("Winter", "Winter Hits"), SeasonalTheme("Karneval", "Karneval Hits"))
        3, 4, 5 -> listOf(SeasonalTheme("Frühling", "Frühling Hits"))
        6, 7, 8 -> listOf(SeasonalTheme("Sommer", "Sommerhits"))
        9, 10 -> listOf(SeasonalTheme("Herbst", "Herbst Playlist"))
        11 -> listOf(SeasonalTheme("Herbst", "Herbst Playlist"), SeasonalTheme("Vorweihnachtszeit", "Advent Lieder"))
        else -> emptyList()
    }
}
