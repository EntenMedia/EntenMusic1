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

/**
 * The rule of [Repeat.ONCE]: while armed, the player repeats its song, and as soon as the song has
 * come round once the repeat is over. Skipping to another song also ends it, so the next song does
 * not repeat by surprise. No Android types, so the rule is tested.
 */
class RepeatOnce {

    var armed = false
        private set

    /** The user chose a repeat mode, [Repeat.ONCE] arms the rule and every other disarms it. */
    fun chosen(repeat: Repeat) {
        armed = repeat == Repeat.ONCE
    }

    /**
     * The player went on to a song, be it the same song coming round again or another one. The
     * one repeat is used up in the first case and cancelled in the second.
     *
     * @return `true` when the player's song repeat has to be switched off now
     */
    fun transitioned(): Boolean {
        if (!armed) return false
        armed = false
        return true
    }

    /** Something else set the player's repeat mode ([playerMode]), which cancels the rule. */
    fun playerModeChanged(playerMode: Int) {
        if (playerMode != Repeat.ONCE.playerMode) armed = false
    }
}
