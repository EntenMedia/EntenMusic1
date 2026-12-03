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

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel

/**
 * Keeps the screens' view models per profile. They read the data of the active profile once, so
 * after a switch of profile they would still show the one before. With a store of their own for
 * every profile they are made new on a switch, and still survive a rotation.
 */
internal class ProfileScopes : ViewModel() {

    private var profileId: String? = null
    private var store = ViewModelStore()

    fun storeFor(id: String?): ViewModelStore {
        if (id != profileId) {
            store.clear()
            store = ViewModelStore()
            profileId = id
        }
        return store
    }

    override fun onCleared() {
        store.clear()
    }
}

/** Gives [content] view models of their own for the profile [profileId]. */
@Composable
internal fun ProfileScope(profileId: String?, content: @Composable () -> Unit) {
    val scopes = viewModel<ProfileScopes>()
    val owner = remember(profileId) {
        val store = scopes.storeFor(profileId)
        object : ViewModelStoreOwner {
            override val viewModelStore = store
        }
    }
    CompositionLocalProvider(LocalViewModelStoreOwner provides owner, content = content)
}
