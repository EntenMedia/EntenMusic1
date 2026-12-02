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
package de.entenmusic.audio

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the user chose for the sound. */
data class AudioState(
    val equalizerEnabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    val loudnessLeveling: Boolean = true,
)

/**
 * The sound settings, kept on the device. The player's service and the screens share this one
 * object, a change reaches the playing song at once.
 */
class AudioSettings(context: Context) {

    private val store = context.getSharedPreferences("audio", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        AudioState(
            equalizerEnabled = store.getBoolean(KEY_EQ_ENABLED, false),
            preset = EqPreset.named(store.getString(KEY_PRESET, null)),
            loudnessLeveling = store.getBoolean(KEY_LOUDNESS, true),
        )
    )
    val state: StateFlow<AudioState> = _state.asStateFlow()

    fun setEqualizerEnabled(enabled: Boolean) {
        store.edit { putBoolean(KEY_EQ_ENABLED, enabled) }
        _state.value = _state.value.copy(equalizerEnabled = enabled)
    }

    fun setPreset(preset: EqPreset) {
        store.edit { putString(KEY_PRESET, preset.name) }
        _state.value = _state.value.copy(preset = preset)
    }

    fun setLoudnessLeveling(enabled: Boolean) {
        store.edit { putBoolean(KEY_LOUDNESS, enabled) }
        _state.value = _state.value.copy(loudnessLeveling = enabled)
    }

    private companion object {
        const val KEY_EQ_ENABLED = "equalizer_enabled"
        const val KEY_PRESET = "equalizer_preset"
        const val KEY_LOUDNESS = "loudness_leveling"
    }
}
