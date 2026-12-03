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
package de.entenmusic.backup

import android.content.ContentResolver
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface BackupNotice {
    data object Exported : BackupNotice
    data class Staged(val appVersion: String) : BackupNotice
    data object WrongPassword : BackupNotice
    data object NotABackup : BackupNotice
    data class TooNew(val backup: Int, val own: Int) : BackupNotice
    data object TooLarge : BackupNotice
    data class Failed(val reason: String) : BackupNotice
}

data class BackupState(val busy: Boolean = false, val notice: BackupNotice? = null)

/** Writes and reads backup files the user picked. The password is only held while it is used. */
class BackupViewModel(
    private val manager: BackupManager,
    private val resolver: ContentResolver,
) : ViewModel() {

    private val _state = MutableStateFlow(BackupState())
    val state: StateFlow<BackupState> = _state.asStateFlow()

    fun noticeShown() {
        _state.value = _state.value.copy(notice = null)
    }

    fun export(target: Uri, password: CharArray) = work(password) {
        val stream = resolver.openOutputStream(target, "wt") ?: error("Die Datei lässt sich nicht schreiben")
        stream.use { manager.export(it, password) }
        BackupNotice.Exported
    }

    fun restore(source: Uri, password: CharArray) = work(password) {
        val stream = resolver.openInputStream(source) ?: error("Die Datei lässt sich nicht lesen")
        when (val result = stream.use { manager.stage(it, password) }) {
            is StageResult.Staged -> BackupNotice.Staged(result.meta.appVersion)
            StageResult.WrongPasswordOrDamaged -> BackupNotice.WrongPassword
            StageResult.NotABackup -> BackupNotice.NotABackup
            is StageResult.TooNew -> BackupNotice.TooNew(result.backupVersion, result.ownVersion)
            StageResult.TooLarge -> BackupNotice.TooLarge
        }
    }

    private fun work(password: CharArray, block: suspend () -> BackupNotice) {
        if (_state.value.busy) return
        _state.value = BackupState(busy = true)
        viewModelScope.launch {
            val notice = try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                BackupNotice.Failed(e.message ?: e.javaClass.simpleName)
            } finally {
                password.fill('\u0000')
            }
            _state.value = BackupState(notice = notice)
        }
    }
}
