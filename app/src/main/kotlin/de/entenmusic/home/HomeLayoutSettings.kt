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

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The layout of the home screen the user chose, kept on the device. */
class HomeLayoutSettings(context: Context) {

    private val store = context.applicationContext.getSharedPreferences("home_layout", Context.MODE_PRIVATE)

    private val _layout = MutableStateFlow(HomeLayout.decode(store.getString(KEY, null)))
    val layout: StateFlow<HomeLayout> = _layout.asStateFlow()

    fun update(change: (HomeLayout) -> HomeLayout) {
        val next = change(_layout.value)
        store.edit { putString(KEY, next.encode()) }
        _layout.value = next
    }

    fun reset() = update { HomeLayout() }

    private companion object {
        const val KEY = "layout"
    }
}
