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

/**
 * A genre or mood to pick on the home screen. YouTube Music's own genre grid is not in the
 * provider, so the playlists of a genre are searched by [query], like the playlists of the season.
 */
data class HomeGenre(val label: String, val query: String)

object HomeGenres {
    val ALL: List<HomeGenre> = listOf(
        "Pop", "Rock", "Schlager", "Dance", "Elektronik", "Hip-Hop", "Metal", "Indie", "Jazz", "Klassik",
        "Country", "R&B", "Reggae", "Soul", "Latin", "Folk", "Chillen", "Party", "Workout", "Fokus",
    ).map { HomeGenre(it, "$it Playlist") }
}
