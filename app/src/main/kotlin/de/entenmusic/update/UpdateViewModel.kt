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
package de.entenmusic.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

data class UpdateState(
    val installed: String,
    val busy: Boolean = false,
    val result: UpdateCheck? = null,
    /** The verified APK, ready to install. */
    val ready: File? = null,
    val error: String? = null,
)

/** Checks for a release, downloads it and has it checked. The install itself is the screen's. */
class UpdateViewModel(
    private val repository: UpdateRepository,
    installedVersion: String,
) : ViewModel() {

    private val installed = AppVersion.parse(installedVersion)
    private val _state = MutableStateFlow(UpdateState(installed = installedVersion))
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    fun check() {
        if (_state.value.busy) return
        val version = installed ?: run {
            _state.value = _state.value.copy(error = "Die eigene Version ist nicht lesbar")
            return
        }
        run { repository.check(version).let { result -> _state.value = _state.value.copy(result = result, ready = null) } }
    }

    fun download() {
        val release = (_state.value.result as? UpdateCheck.Available)?.release ?: return
        if (_state.value.busy) return
        run { _state.value = _state.value.copy(ready = repository.download(release)) }
    }

    private fun run(block: suspend () -> Unit) {
        _state.value = _state.value.copy(busy = true, error = null)
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = e.message ?: e.javaClass.simpleName)
            }
            _state.value = _state.value.copy(busy = false)
        }
    }
}
