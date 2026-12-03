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
import android.content.Intent
import android.media.MediaRouter2
import android.os.Build
import android.provider.Settings

/**
 * Opens the system's own choice of where the sound goes (speaker, Bluetooth, cast). The app has no
 * list of devices of its own: Android decides what is offered and does the switching.
 */
object OutputPicker {

    /** What [open] will show, for the text of the button. */
    enum class Kind { OUTPUT_SWITCHER, VOLUME_PANEL, BLUETOOTH_SETTINGS }

    val kind: Kind
        get() = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE -> Kind.OUTPUT_SWITCHER
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> Kind.VOLUME_PANEL
            else -> Kind.BLUETOOTH_SETTINGS
        }

    /** @return `false` when the system had nothing to open */
    fun open(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (MediaRouter2.getInstance(context).showSystemOutputSwitcher()) return true
        }
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) Settings.Panel.ACTION_VOLUME
        else Settings.ACTION_BLUETOOTH_SETTINGS
        return try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (_: android.content.ActivityNotFoundException) {
            false
        }
    }
}
