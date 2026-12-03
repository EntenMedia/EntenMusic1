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
import org.junit.Assert.assertEquals
import org.junit.Test

class DataSaverTest {

    @Test
    fun offIsAlwaysHigh() {
        assertEquals(StreamQuality.HIGH, streamQualityFor(DataSaver.OFF, onMeteredNetwork = true))
        assertEquals(StreamQuality.HIGH, streamQualityFor(DataSaver.OFF, onMeteredNetwork = false))
    }

    @Test
    fun meteredSavesOnlyOnAMeteredNetwork() {
        assertEquals(StreamQuality.LOW, streamQualityFor(DataSaver.METERED, onMeteredNetwork = true))
        assertEquals(StreamQuality.HIGH, streamQualityFor(DataSaver.METERED, onMeteredNetwork = false))
    }

    @Test
    fun alwaysSavesEverywhere() {
        assertEquals(StreamQuality.LOW, streamQualityFor(DataSaver.ALWAYS, onMeteredNetwork = false))
    }

    @Test
    fun anUnknownNameIsOff() {
        assertEquals(DataSaver.OFF, DataSaver.named(null))
        assertEquals(DataSaver.OFF, DataSaver.named("X"))
        assertEquals(DataSaver.ALWAYS, DataSaver.named("ALWAYS"))
    }
}
