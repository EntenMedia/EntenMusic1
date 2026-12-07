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

import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.util.UnstableApi
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs
import kotlin.math.max

/**
 * The loudness of the sound that is just played: the audio processor writes the highest value it
 * saw, whoever asks takes it and starts again from zero. A value from 0 to 1.
 */
object LevelTap {
    private val bits = AtomicInteger(0)

    fun offer(level: Float) {
        // Only ever raise it until somebody takes it, so a short peak isn't overwritten by a quiet block
        while (true) {
            val current = bits.get()
            if (Float.fromBits(current) >= level) return
            if (bits.compareAndSet(current, level.toBits())) return
        }
    }

    /** The highest level since the last call. */
    fun take(): Float = Float.fromBits(bits.getAndSet(0))
}

/**
 * Looks at the decoded sound on its way to the speaker and leaves it as it is. It reads about every
 * third value of the 16-bit sound, which is enough for a display and costs next to nothing.
 */
@UnstableApi
class PeakProcessor : BaseAudioProcessor() {

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        return inputAudioFormat
    }

    override fun queueInput(inputBuffer: ByteBuffer) {
        val size = inputBuffer.remaining()
        if (size == 0) return
        val look = inputBuffer.duplicate().order(ByteOrder.nativeOrder())
        var peak = 0
        var at = look.position()
        val end = look.limit() - 1
        while (at < end) {
            peak = max(peak, abs(look.getShort(at).toInt()))
            at += 6
        }
        LevelTap.offer(peak / 32768f)
        val out = replaceOutputBuffer(size)
        out.put(inputBuffer)
        out.flip()
    }
}

/**
 * How loud a song was, place by place, as far as it was heard: one value for every
 * [BUCKET_MS] milliseconds, `-1` for a place that was not played yet. It comes from the sound that
 * really played, so a part nobody listened to has no shape yet.
 */
class Waveform(val lengthMs: Long) {
    private val levels = FloatArray(((lengthMs / BUCKET_MS) + 1).toInt().coerceIn(1, MAX_BUCKETS)) { -1f }

    /** The highest level recorded so far. */
    @Volatile
    var peak: Float = 0f
        private set

    @Synchronized
    fun record(positionMs: Long, level: Float) {
        if (positionMs < 0 || positionMs > lengthMs) return
        val index = (positionMs / BUCKET_MS).toInt().coerceIn(0, levels.lastIndex)
        levels[index] = max(levels[index], level)
        if (level > peak) peak = level
    }

    /** The highest level between the two places, `-1` when none of it was played. */
    @Synchronized
    fun levelBetween(fromMs: Long, toMs: Long): Float {
        val from = (fromMs / BUCKET_MS).toInt().coerceIn(0, levels.lastIndex)
        val to = (max(toMs - 1, fromMs) / BUCKET_MS).toInt().coerceIn(from, levels.lastIndex)
        var best = -1f
        for (index in from..to) best = max(best, levels[index])
        return best
    }

    companion object {
        const val BUCKET_MS = 100L
        private const val MAX_BUCKETS = 20_000
    }
}

/** The waveforms of the last songs, kept in memory only: they are gone when the app is closed. */
object Waveforms {
    private const val KEEP = 30
    private val songs = object : LinkedHashMap<String, Waveform>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Waveform>?) = size > KEEP
    }

    @Synchronized
    fun of(songId: String?): Waveform? = songId?.let { songs[it] }

    /** Notes the [level] heard at [positionMs] of the song [songId], which is [durationMs] long. */
    @Synchronized
    fun record(songId: String?, positionMs: Long, durationMs: Long, level: Float) {
        if (songId == null || durationMs <= 0 || positionMs < 0) return
        val known = songs[songId]
        val waveform = if (known != null && abs(known.lengthMs - durationMs) < 2_000) known
        else Waveform(durationMs).also { songs[songId] = it }
        waveform.record(positionMs, level)
    }
}
