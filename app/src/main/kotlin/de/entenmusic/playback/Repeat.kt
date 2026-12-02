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

import androidx.media3.common.Player

/**
 * How the queue repeats.
 *
 * - [ALL] plays the whole queue (the playlist) again from the start after its last song.
 * - [ONCE] plays the current song one more time, then goes back to [OFF].
 * - [ONE] plays the current song over and over until the user changes it.
 *
 * [ONCE] has no mode of the player's own, it runs as [Player.REPEAT_MODE_ONE] until the song has
 * come round once, see [RepeatOnce].
 */
enum class Repeat(val playerMode: Int) {
    OFF(Player.REPEAT_MODE_OFF),
    ALL(Player.REPEAT_MODE_ALL),
    ONCE(Player.REPEAT_MODE_ONE),
    ONE(Player.REPEAT_MODE_ONE);

    /** The mode a tap on the repeat button switches to: off, playlist, song once, song endless. */
    fun next(): Repeat = entries[(ordinal + 1) % entries.size]

    companion object {
        /** The mode the player is in, [once] says whether its song repeat is the single one. */
        fun of(playerMode: Int, once: Boolean = false): Repeat = when {
            playerMode == Player.REPEAT_MODE_ONE -> if (once) ONCE else ONE
            playerMode == Player.REPEAT_MODE_ALL -> ALL
            else -> OFF
        }
    }
}
