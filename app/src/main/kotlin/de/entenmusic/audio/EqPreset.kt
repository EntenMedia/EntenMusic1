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

import kotlin.math.ln

/**
 * Equalizer presets. A preset is a curve in dB at five reference frequencies, the bands every
 * Android equalizer has about (60, 230, 910, 3600 and 14000 Hz). A device with other bands gets
 * the curve read off between the reference points, see [levels].
 */
enum class EqPreset(val label: String, private val gainsDb: List<Float>) {
    FLAT("Aus (flach)", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS("Bass", listOf(6f, 4f, 0f, 0f, 0f)),
    TREBLE("Höhen", listOf(0f, 0f, 0f, 3f, 6f)),
    ROCK("Rock", listOf(5f, 3f, -1f, 3f, 5f)),
    POP("Pop", listOf(-1f, 2f, 4f, 2f, -1f)),
    TECHNO("Techno", listOf(6f, 3f, 0f, 2f, 4f)),
    EURODANCE("Eurodance", listOf(5f, 2f, -1f, 3f, 5f)),
    CLASSICAL("Klassik", listOf(3f, 2f, -1f, 2f, 3f)),
    VOICE("Stimme", listOf(-3f, 0f, 4f, 4f, 1f));

    /**
     * The level for each band, in millibels, kept inside what the device can do.
     *
     * @param centerHz the centre frequency of each band of the device
     * @param minMb the lowest level the device allows
     * @param maxMb the highest level the device allows
     */
    fun levels(centerHz: List<Int>, minMb: Int, maxMb: Int): List<Int> =
        centerHz.map { hz ->
            (gainAt(hz) * 100).toInt().coerceIn(minMb, maxMb)
        }

    /** The curve at [hz], straight between the reference points on a log scale of frequency. */
    internal fun gainAt(hz: Int): Float {
        if (hz <= REFERENCE_HZ.first()) return gainsDb.first()
        if (hz >= REFERENCE_HZ.last()) return gainsDb.last()

        val upper = REFERENCE_HZ.indexOfFirst { it >= hz }
        val lower = upper - 1
        val share = (ln(hz.toDouble()) - ln(REFERENCE_HZ[lower].toDouble())) /
                (ln(REFERENCE_HZ[upper].toDouble()) - ln(REFERENCE_HZ[lower].toDouble()))
        return (gainsDb[lower] + (gainsDb[upper] - gainsDb[lower]) * share).toFloat()
    }

    companion object {
        val REFERENCE_HZ = listOf(60, 230, 910, 3600, 14000)

        /** The preset saved under [name], flat when there is none. */
        fun named(name: String?): EqPreset = entries.firstOrNull { it.name == name } ?: FLAT
    }
}
