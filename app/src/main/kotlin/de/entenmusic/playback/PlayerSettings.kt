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
package de.entenmusic.playback

import android.content.Context
import androidx.core.content.edit

/** Whether the player opens by itself when a song is started, in a small file of its own. */
class PlayerSettings(context: Context) {

    private val store = context.applicationContext.getSharedPreferences("player", Context.MODE_PRIVATE)

    var openOnPlay: Boolean
        get() = store.getBoolean("open_on_play", true)
        set(value) = store.edit { putBoolean("open_on_play", value) }

    /** Whether the queue is kept and put back when the app starts again. */
    var keepQueue: Boolean
        get() = store.getBoolean("keep_queue", true)
        set(value) = store.edit { putBoolean("keep_queue", value) }

    /** Whether leaving the app while the player is in front and playing shrinks it to a small window. */
    var pictureInPicture: Boolean
        get() = store.getBoolean("picture_in_picture", true)
        set(value) = store.edit { putBoolean("picture_in_picture", value) }

    /** Playback speed, 1 is as the song is. */
    var speed: Float
        get() = store.getFloat("speed", 1f)
        set(value) = store.edit { putFloat("speed", value) }

    /** Pitch, 1 is as the song is; speed and pitch are set apart. */
    var pitch: Float
        get() = store.getFloat("pitch", 1f)
        set(value) = store.edit { putFloat("pitch", value) }

    /** Whether silences within a song are skipped. */
    var skipSilence: Boolean
        get() = store.getBoolean("skip_silence", false)
        set(value) = store.edit { putBoolean("skip_silence", value) }
}
