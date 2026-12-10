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

import de.entenmusic.playback.KnownSongs
import de.entenmusic.playback.SongIds
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.model.UserSong
import me.knighthat.kreate3.database.model.UserSongView
import me.knighthat.kreate3.database.repository.UserSongRepository
import kotlin.time.Clock
import kotlin.time.Instant

/** How the favorites are ordered. */
enum class FavoriteSort { NEWEST, TITLE, ARTIST, LENGTH }

/**
 * The songs the user marked as favorites: a heart in the player marks and unmarks, the list shows
 * them, sorted as asked. A favorite is a liked song of the library; a disliked one (a negative
 * time) is none.
 */
class FavoritesViewModel(
    private val songs: UserSongRepository,
    private val youTube: me.knighthat.kreate3.provider.youtube.YouTubeProvider,
    private val store: SongStore,
    private val candidates: de.entenmusic.ai.YouTubeCandidateSource,
) : ViewModel() {

    private val _list = MutableStateFlow<List<UserSongView>>(emptyList())
    val list: StateFlow<List<UserSongView>> = _list.asStateFlow()

    private val _disliked = MutableStateFlow<List<UserSongView>>(emptyList())

    /** The songs marked as not liked. */
    val disliked: StateFlow<List<UserSongView>> = _disliked.asStateFlow()

    private val _sort = MutableStateFlow(FavoriteSort.NEWEST)
    val sort: StateFlow<FavoriteSort> = _sort.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    /** Whether the song is a favorite, again whenever it changes. */
    fun isFavorite(songId: String): Flow<Boolean> = songs.find(songId).map { it.isFavorite() }

    fun refresh() {
        viewModelScope.launch {
            try {
                _list.value = sorted(songs.listLiked(emptySet()), _sort.value)
                _disliked.value = songs.listDisliked(emptySet())
                _error.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.javaClass.simpleName
            }
        }
    }

    fun sortBy(order: FavoriteSort) {
        _sort.value = order
        _list.value = sorted(_list.value, order)
    }

    /** Marks the song, or takes the mark away when it is one already. */
    fun toggle(songId: String, currentlyFavorite: Boolean) = react(
        songId,
        if (currentlyFavorite) null else Clock.System.now(),
    ) { it.isFavorite() != currentlyFavorite }

    /**
     * Whether the song is disliked, again whenever it changes. A disliked song is skipped by the
     * endless mix and can be taken back from the list in the favorites.
     */
    fun isDisliked(songId: String): Flow<Boolean> = songs.find(songId).map { it.isDisliked() }

    /** Marks the song as not liked, or takes that back. A disliked song is no favorite any more. */
    fun dislike(songId: String, currentlyDisliked: Boolean) = react(
        songId,
        if (currentlyDisliked) null else Instant.fromEpochMilliseconds(-Clock.System.now().toEpochMilliseconds()),
    ) { it.isDisliked() != currentlyDisliked }

    /** Sets the reaction of the song (the time of a like, minus the time of a dislike, or none). */
    private fun react(songId: String, likedAt: Instant?, changed: (UserSongView?) -> Boolean) {
        viewModelScope.launch {
            try {
                val mark = { it: UserSong -> it.copy(likedAt = likedAt) }
                val done = try {
                    songs.update(songId, mark)
                    // An update of a song that is not stored may change nothing and not fail
                    changed(songs.find(songId).first())
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    false
                }
                if (!done) {
                    // A song from a search or a chart is not stored yet, the entry of the library links to a stored song
                    val remote = candidates.remoteSong(songId)
                        ?: if (SongIds.isYouTube(songId)) youTube.songDetails(songId) else KnownSongs.get(songId)
                    if (remote == null) error("Song $songId konnte nicht geladen werden")
                    store.store(remote)
                    songs.update(songId, mark)
                }
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.javaClass.simpleName
            }
        }
    }

    internal companion object {
        fun UserSongView?.isFavorite(): Boolean = this?.likedAt?.isLiked() == true

        fun UserSongView?.isDisliked(): Boolean = this?.likedAt?.let { !it.isLiked() } == true

        private fun Instant.isLiked() = toEpochMilliseconds() >= 0

        fun sorted(list: List<UserSongView>, order: FavoriteSort): List<UserSongView> = when (order) {
            FavoriteSort.NEWEST -> list.sortedByDescending { it.likedAt }
            FavoriteSort.TITLE -> list.sortedBy { it.name.orEmpty().lowercase() }
            FavoriteSort.ARTIST -> list.sortedBy { it.artists.firstOrNull().orEmpty().lowercase() }
            FavoriteSort.LENGTH -> list.sortedBy { it.duration }
        }
    }
}
