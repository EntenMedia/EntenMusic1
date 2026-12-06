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

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class RemoteKind { PLAYLIST, ALBUM, ARTIST }

/** What the list screen of YouTube Music is asked to show. */
data class RemoteTarget(val kind: RemoteKind, val id: String, val title: String, val image: String?)

/**
 * Lets any screen (a song's menu, say) open an album, artist or playlist of YouTube Music without
 * knowing how the app switches screens: the main screen watches [target] and opens it.
 */
class RemoteNavigator {
    private val _target = MutableStateFlow<RemoteTarget?>(null)
    val target: StateFlow<RemoteTarget?> = _target.asStateFlow()

    fun open(kind: RemoteKind, id: String, title: String, image: String?) {
        _target.value = RemoteTarget(kind, id, title, image)
    }

    fun consumed() {
        _target.value = null
    }
}
