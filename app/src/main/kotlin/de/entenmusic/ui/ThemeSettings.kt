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
package de.entenmusic.ui

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import me.knighthat.kreate3.database.ActiveUser

/** The theme of each profile. A profile without a choice has [ThemeChoice.DEFAULT]. */
class ThemeSettings(context: Context, private val activeUser: ActiveUser) {

    private val store = context.getSharedPreferences("theme", Context.MODE_PRIVATE)
    private val changes = MutableStateFlow(0)

    /** The theme of the active profile, it follows a switch of profile. */
    val choice: Flow<ThemeChoice> = combine(activeUser.id, changes) { id, _ -> id }
        .map { id -> ThemeChoice.fromName(store.getString(keyOf(id), null)) }
        // The first read of the file is disk work, off the main thread
        .flowOn(Dispatchers.IO)

    fun set(choice: ThemeChoice) {
        store.edit { putString(keyOf(activeUser.id.value), choice.name) }
        changes.update { it + 1 }
    }

    private fun keyOf(userId: String?) = "theme_${userId ?: "none"}"
}
