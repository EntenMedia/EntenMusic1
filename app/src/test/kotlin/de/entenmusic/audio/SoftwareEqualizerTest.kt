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

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.util.UnstableApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.sqrt

@OptIn(UnstableApi::class)
class SoftwareEqualizerTest {

    private fun tone(hz: Double, frames: Int): ShortArray =
        ShortArray(frames * 2) { (8000 * sin(2 * PI * hz * (it / 2) / RATE)).toInt().toShort() }

    private fun run(eq: SoftwareEqualizer, input: ShortArray): ShortArray {
        eq.configure(AudioProcessor.AudioFormat(RATE, 2, C.ENCODING_PCM_16BIT))
        eq.flush(AudioProcessor.StreamMetadata.DEFAULT)
        val buffer = ByteBuffer.allocate(input.size * 2).order(ByteOrder.nativeOrder())
        input.forEach { buffer.putShort(it) }
        buffer.flip()
        eq.queueInput(buffer)
        val out = eq.output.order(ByteOrder.nativeOrder())
        return ShortArray(out.remaining() / 2) { out.short }
    }

    /** The level of the second half of the sound, after the filters settled. */
    private fun rms(sound: ShortArray): Double {
        val half = sound.drop(sound.size / 2)
        return sqrt(half.sumOf { it.toDouble() * it } / half.size)
    }

    @Test
    fun `off or flat leaves the sound as it is`() {
        val input = tone(1000.0, 8000)
        val off = run(SoftwareEqualizer(), input)
        assertEquals(input.toList(), off.toList())
        val flat = SoftwareEqualizer().apply { set(true, EqPreset.FLAT) }
        assertEquals(input.toList(), run(flat, input).toList())
    }

    @Test
    fun `bass preset raises a low tone and leaves a middle one almost alone`() {
        val bass = SoftwareEqualizer().apply { set(true, EqPreset.BASS) }
        val low = tone(60.0, 20000)
        assertTrue(rms(run(bass, low)) > rms(low) * 1.5)
        val middle = tone(3600.0, 20000)
        val ratio = rms(run(SoftwareEqualizer().apply { set(true, EqPreset.BASS) }, middle)) / rms(middle)
        assertTrue("ratio $ratio", ratio in 0.9..1.15)
    }

    private companion object {
        const val RATE = 44100
    }
}
