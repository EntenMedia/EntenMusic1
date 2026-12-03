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

import me.knighthat.kreate3.constant.StreamQuality

/** When the app plays at a lower quality to use less data. */
enum class DataSaver {
    OFF,

    /** Only on a network the system counts as metered, like mobile data. */
    METERED,
    ALWAYS;

    companion object {
        /** The mode saved as [name], [OFF] for anything else. */
        fun named(name: String?): DataSaver = entries.firstOrNull { it.name == name } ?: OFF
    }
}

/** The quality to ask YouTube for. */
fun streamQualityFor(mode: DataSaver, onMeteredNetwork: Boolean): StreamQuality = when {
    mode == DataSaver.ALWAYS -> StreamQuality.LOW
    mode == DataSaver.METERED && onMeteredNetwork -> StreamQuality.LOW
    else -> StreamQuality.HIGH
}
