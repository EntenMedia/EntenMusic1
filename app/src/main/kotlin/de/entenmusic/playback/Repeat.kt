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
 * How the queue repeats. [ALL] plays the whole queue (the playlist) again from the start after its
 * last song, [ONE] plays the current song over and over until the user changes it.
 */
enum class Repeat(val playerMode: Int) {
    OFF(Player.REPEAT_MODE_OFF),
    ALL(Player.REPEAT_MODE_ALL),
    ONE(Player.REPEAT_MODE_ONE);

    /** The mode a tap on the repeat button switches to: off, whole playlist, one song, off. */
    fun next(): Repeat = entries[(ordinal + 1) % entries.size]

    companion object {
        fun of(playerMode: Int): Repeat = entries.firstOrNull { it.playerMode == playerMode } ?: OFF
    }
}
