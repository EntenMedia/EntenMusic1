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

import kotlin.math.pow

/**
 * Evens out how loud songs are. YouTube says how much louder than its reference a song is, so a
 * loud song is turned down and a quiet one up. A cut is made with the player's volume, a boost
 * with a loudness enhancer, because a volume cannot go above full. Both are kept small so that
 * a wrong value from YouTube does not make a song silent or painfully loud.
 */
object LoudnessLeveler {

    const val MAX_CUT_DB = 12.0
    const val MAX_BOOST_DB = 6.0

    /**
     * @property volume the player's volume, 1 for no cut
     * @property boostMb the boost in millibels, 0 for none
     */
    data class Level(val volume: Float, val boostMb: Int) {
        companion object {
            val NONE = Level(1f, 0)
        }
    }

    /** @param loudnessDb what YouTube says, positive when louder than the reference, `null` unknown */
    fun level(loudnessDb: Double?): Level {
        if (loudnessDb == null || loudnessDb.isNaN()) return Level.NONE

        return if (loudnessDb > 0) {
            val cut = loudnessDb.coerceAtMost(MAX_CUT_DB)
            Level((10.0.pow(-cut / 20.0)).toFloat(), 0)
        } else {
            val boost = (-loudnessDb).coerceAtMost(MAX_BOOST_DB)
            Level(1f, (boost * 100).toInt())
        }
    }
}
