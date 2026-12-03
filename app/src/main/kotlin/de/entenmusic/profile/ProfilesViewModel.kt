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
package de.entenmusic.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entenmusic.ProfileUserSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.repository.UserRepository
import me.knighthat.kreate3.preferences.Profile
import me.knighthat.kreate3.preferences.ProfileManager

data class ProfileItem(val id: String, val name: String, val active: Boolean) {
    val isDefault: Boolean get() = id == Profile.DEFAULT_ID
}

/** The profiles, creating, switching, renaming and deleting them. */
class ProfilesViewModel(
    private val manager: ProfileManager,
    private val sync: ProfileUserSync,
    private val users: UserRepository,
) : ViewModel() {

    val profiles: StateFlow<List<ProfileItem>> =
        combine(manager.ids, manager.activeId, users.all()) { ids, active, all ->
            val names = all.associate { it.id to it.name }
            ids.map { id -> ProfileItem(id, names[id].orEmpty().ifBlank { id.take(8) }, id == active) }
                // The default one first, then by name
                .sortedWith(compareByDescending<ProfileItem> { it.isDefault }.thenBy { it.name.lowercase() })
        }.map { it }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun errorShown() {
        _error.value = null
    }

    fun create(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        guarded { if (sync.createProfile(trimmed) == null) _error.value = "Das Profil konnte nicht gespeichert werden" }
    }

    fun switchTo(item: ProfileItem) {
        if (item.active) return
        guarded { if (!manager.switchTo(item.id)) _error.value = "Das Profil gibt es nicht mehr" }
    }

    fun rename(item: ProfileItem, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        guarded { users.rename(item.id, trimmed) }
    }

    /** The default profile and the one in use are not deleted. */
    fun delete(item: ProfileItem) {
        if (item.isDefault || item.active) return
        guarded { sync.deleteProfile(item.id) }
    }

    private fun guarded(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: e.javaClass.simpleName
            }
        }
    }
}
