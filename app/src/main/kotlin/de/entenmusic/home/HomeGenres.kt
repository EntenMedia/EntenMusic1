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
 * A genre, mood or theme to pick on the home screen. YouTube Music's own grid of moods and genres
 * is not in the provider, so the playlists of an entry are searched by [query], like the
 * playlists of the season.
 */
data class HomeGenre(val label: String, val query: String, val color: Long = 0xFF9E9E9E)

/**
 * The picks of the home screen, after the grid of YouTube Music: moods and moments (workout,
 * focus, sleep), themes (film music, gaming) and the genres of music itself.
 */
object HomeGenres {

    /** Moods and moments, with the query where "<label> Playlist" would find the wrong thing. */
    private val MOODS = listOf(
        "Fitness & Workout" to "Workout Fitness Playlist",
        "Gute Laune" to "Gute Laune Playlist",
        "Energie" to "Energie Boost Playlist",
        "Chillen" to "Chillen Playlist",
        "Entspannen" to "Entspannen Playlist",
        "Fokus" to "Fokus Konzentration Playlist",
        "Lernen" to "Lernen Konzentration Musik Playlist",
        "Schlafen" to "Einschlafen Schlafmusik Playlist",
        "Romantik" to "Romantik Liebeslieder Playlist",
        "Traurig" to "Traurige Lieder Playlist",
        "Party" to "Party Playlist",
        "Autofahrt" to "Autofahrt Roadtrip Playlist",
        "Unterwegs" to "Unterwegs Pendeln Playlist",
        "Kochen" to "Kochen Musik Playlist",
    )

    /** Themes beyond the style of the music. */
    private val THEMES = listOf(
        "Filmmusik" to "Filmmusik Soundtrack Playlist",
        "Gaming-Musik" to "Gaming Musik Playlist",
        "Anime" to "Anime Soundtrack Playlist",
        "Musical" to "Musical Playlist",
        "Serien-Soundtracks" to "Serien Soundtrack Playlist",
        "Hintergrundmusik" to "Hintergrundmusik Playlist",
        "Kindermusik" to "Kinderlieder Playlist",
        "Weihnachten" to "Weihnachtslieder Playlist",
        "Sommer" to "Sommerhits Playlist",
    )

    private val STYLES = listOf(
        "Pop", "Rock", "Schlager", "Deutschrap", "Hip-Hop", "Deutschrock", "Dance", "Elektronik",
        "House", "Techno", "Metal", "Punk", "Indie", "Lo-Fi", "Ambient", "Jazz", "Klassik", "Blues",
        "Country", "R&B", "Reggae", "Soul", "Latin", "K-Pop", "Folk", "Volksmusik", "Gospel",
        "Disco", "80er", "90er", "2000er", "Jumpstyle", "Hardstyle", "Drum & Bass", "Trance", "Dancehall",
    ).map { it to "$it Playlist" }

    /** The coloured dots, one after the other so neighbours differ, as an aid to find a pick again. */
    private val DOTS = listOf(
        0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF7CB342, 0xFF00ACC1, 0xFF1E88E5, 0xFF5E35B1, 0xFFD81B60,
    )

    /** The dot colour of the [index]-th pick, the same row of colours for the picks of the user. */
    fun colorAt(index: Int): Long = DOTS[index % DOTS.size]

    private fun dotted(entries: List<Pair<String, String>>, offset: Int): List<HomeGenre> =
        entries.mapIndexed { index, (label, query) -> HomeGenre(label, query, DOTS[(index + offset) % DOTS.size]) }

    /** The pure genres of music, they fill the top two rows of the grid. */
    val GENRES: List<HomeGenre> = dotted(STYLES, 0)

    /** Moods, moments and themes, they fill the bottom two rows of the grid. */
    val MOODS_AND_THEMES: List<HomeGenre> = dotted(MOODS + THEMES, 3)

    val ALL: List<HomeGenre> = GENRES + MOODS_AND_THEMES
}
