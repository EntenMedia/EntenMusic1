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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.model.UserPlaylist
import me.knighthat.kreate3.provider.youtube.YouTubeProvider

data class YouTubePlaylistsState(
    val loading: Boolean = true,
    val playlists: List<UserPlaylist> = emptyList(),
    val signedIn: Boolean = true,
    val error: String? = null,
)

/**
 * The playlists of the user's YouTube and YouTube Music account: the ones they made and the ones
 * they saved. They are read from the account's library, nothing is copied into the app.
 */
class YouTubePlaylistsViewModel(private val youTube: YouTubeProvider) : ViewModel() {

    private val _state = MutableStateFlow(YouTubePlaylistsState())
    val state: StateFlow<YouTubePlaylistsState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = YouTubePlaylistsState(loading = true)
        viewModelScope.launch {
            _state.value = try {
                if (!youTube.isSignedIn()) {
                    YouTubePlaylistsState(loading = false, signedIn = false)
                } else {
                    val lists = youTube.libraryPlaylists()
                    if (lists == null) YouTubePlaylistsState(loading = false, error = "YouTube Music hat die Playlists nicht geliefert.")
                    else YouTubePlaylistsState(loading = false, playlists = lists.filter { it.remoteId != null })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                YouTubePlaylistsState(loading = false, error = e.message ?: e.javaClass.simpleName)
            }
        }
    }
}
