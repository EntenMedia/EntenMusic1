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

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import me.knighthat.kreate3.provider.youtube.YouTubeItem
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import me.knighthat.kreate3.provider.youtube.YouTubeSearchFilter
import java.text.Normalizer

/** What asking YouTube Music about a genre came to. */
enum class GenreVerdict { EXISTS, UNKNOWN, UNREACHABLE }

/**
 * Checks that a genre or mood a user wants to add is something YouTube Music knows. It has no list
 * of genres the app could ask, so the check is a search: the genre counts as real when the songs
 * and playlists YouTube Music finds for it carry its name in their titles or artists often enough.
 * A made-up word finds nothing like that. It is a plausibility check, not a registry.
 */
class GenreCheck(private val youTube: YouTubeProvider) {

    suspend fun check(label: String): GenreVerdict {
        val wanted = fold(label)
        if (wanted.isEmpty()) return GenreVerdict.UNKNOWN
        return try {
            val (songs, playlists) = coroutineScope {
                val songs = async { youTube.search(label, YouTubeSearchFilter.SONGS).items }
                val lists = async { youTube.search("$label Playlist", YouTubeSearchFilter.FEATURED_PLAYLISTS).items }
                songs.await() to lists.await()
            }
            val hits = (songs + playlists).count { item -> texts(item).any { fold(it).contains(wanted) } }
            if (hits >= MIN_HITS) GenreVerdict.EXISTS else GenreVerdict.UNKNOWN
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            GenreVerdict.UNREACHABLE
        }
    }

    private fun texts(item: YouTubeItem): List<String> = when (item) {
        is YouTubeItem.SongItem ->
            listOfNotNull(item.song.song.name) + item.song.artists.mapNotNull { it.name } +
                listOfNotNull(item.song.album?.name)
        is YouTubeItem.PlaylistItem -> listOf(item.playlist.name)
        is YouTubeItem.AlbumItem -> listOfNotNull(item.album.name)
        is YouTubeItem.ArtistItem -> emptyList()
    }

    internal companion object {
        const val MIN_HITS = 3

        /** Lower case without accents, so "Électro" and "electro" are the same. */
        fun fold(text: String): String =
            Normalizer.normalize(text, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase().trim()
    }
}
