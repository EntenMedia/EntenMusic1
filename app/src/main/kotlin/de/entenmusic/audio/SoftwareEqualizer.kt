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
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * An equalizer that works in the sound itself, for devices whose system equalizer refuses to start.
 * Five peaking filters sit at the centres of [EqPreset] (60, 230, 910, 3600 and 14000 Hz). With the
 * gains at zero or when it is off the sound passes unchanged. The settings may come from any thread.
 */
@UnstableApi
class SoftwareEqualizer : BaseAudioProcessor() {

    @Volatile private var enabled = false
    @Volatile private var gainsDb = FloatArray(CENTERS.size)
    @Volatile private var version = 0

    private var builtVersion = -1
    private var sampleRate = 0
    private var channels = 0
    private var coefficients = Array(CENTERS.size) { DoubleArray(5) }
    // The last two inputs and outputs of each filter and channel
    private var state = Array(CENTERS.size) { Array(0) { DoubleArray(4) } }

    /** Turns it on with the curve of [preset], or off. */
    fun set(enabled: Boolean, preset: EqPreset) {
        gainsDb = FloatArray(CENTERS.size) { preset.gainAt(CENTERS[it]) }
        this.enabled = enabled && preset != EqPreset.FLAT
        version++
    }

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        sampleRate = inputAudioFormat.sampleRate
        channels = inputAudioFormat.channelCount
        state = Array(CENTERS.size) { Array(channels) { DoubleArray(4) } }
        builtVersion = -1
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val out = replaceOutputBuffer(size).order(ByteOrder.nativeOrder())
        if (!enabled) {
            out.put(inputBuffer)
            out.flip()
            return
        }
        if (builtVersion != version) build()

        val input = inputBuffer.order(ByteOrder.nativeOrder())
        var channel = 0
        while (input.remaining() >= 2) {
            var x = input.short.toDouble()
            for (band in CENTERS.indices) {
                val c = coefficients[band]
                val s = state[band][channel]
                val y = c[0] * x + c[1] * s[0] + c[2] * s[1] - c[3] * s[2] - c[4] * s[3]
                s[1] = s[0]; s[0] = x
                s[3] = s[2]; s[2] = y
                x = y
            }
            out.putShort(x.coerceIn(-32768.0, 32767.0).toInt().toShort())
            if (++channel == channels) channel = 0
        }
        out.flip()
    }

    override fun onFlush(streamMetadata: AudioProcessor.StreamMetadata) {
        // A new place in the song: the memory of the filters would only click
        state.forEach { band -> band.forEach { it.fill(0.0) } }
    }

    /** The filter coefficients for the gains, as in the "Audio EQ Cookbook" (peaking filter). */
    private fun build() {
        val gains = gainsDb
        builtVersion = version
        for (band in CENTERS.indices) {
            val a = 10.0.pow(gains[band] / 40.0)
            val w0 = 2 * PI * CENTERS[band] / sampleRate
            val alpha = sin(w0) / (2 * Q)
            val a0 = 1 + alpha / a
            coefficients[band] = doubleArrayOf(
                (1 + alpha * a) / a0,
                -2 * cos(w0) / a0,
                (1 - alpha * a) / a0,
                -2 * cos(w0) / a0,
                (1 - alpha / a) / a0,
            )
        }
    }

    companion object {
        val CENTERS = EqPreset.REFERENCE_HZ
        private const val Q = 0.9
    }
}
