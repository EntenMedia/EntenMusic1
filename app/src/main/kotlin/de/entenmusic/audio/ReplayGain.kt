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

import androidx.media3.common.Metadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.metadata.id3.TextInformationFrame
import androidx.media3.extractor.metadata.vorbis.VorbisComment

/**
 * The ReplayGain of a song file: the change in dB the file's own tags ask for so that it plays at
 * the common loudness (ID3 `TXXX` frames of MP3, Vorbis comments of FLAC, Ogg and Opus). It
 * serves songs that YouTube says nothing about, see [LoudnessLeveler].
 */
@UnstableApi
object ReplayGain {
    private const val TRACK = "REPLAYGAIN_TRACK_GAIN"
    private const val ALBUM = "REPLAYGAIN_ALBUM_GAIN"

    /** The change the tags ask for (the track's before the album's), `null` when there is none. */
    fun gainDb(metadata: Metadata?): Double? {
        if (metadata == null) return null
        var track: Double? = null
        var album: Double? = null
        for (index in 0 until metadata.length()) {
            when (val entry = metadata[index]) {
                is TextInformationFrame -> if (entry.id == "TXXX") {
                    val value = entry.values.firstOrNull()
                    when {
                        entry.description.equals(TRACK, ignoreCase = true) -> track = parseReplayGain(value)
                        entry.description.equals(ALBUM, ignoreCase = true) -> album = parseReplayGain(value)
                    }
                }
                is VorbisComment -> when {
                    entry.key.equals(TRACK, ignoreCase = true) -> track = parseReplayGain(entry.value)
                    entry.key.equals(ALBUM, ignoreCase = true) -> album = parseReplayGain(entry.value)
                }
            }
        }
        return track ?: album
    }
}

/** `-7.20 dB`, `+3,1 dB` or `-4` to the number; anything else, and absurd values, to `null`. */
internal fun parseReplayGain(text: String?): Double? {
    val number = text?.let { Regex("[-+]?\\d+(?:[.,]\\d+)?").find(it)?.value } ?: return null
    val value = number.replace(',', '.').toDoubleOrNull() ?: return null
    return value.takeIf { !it.isNaN() && it in -60.0..60.0 }
}
