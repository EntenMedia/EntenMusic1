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
package de.entenmusic.ai

import me.knighthat.kreate3.database.model.PeriodPlay
import me.knighthat.kreate3.database.model.UserSongView
import me.knighthat.kreate3.database.repository.RemoteSong

private const val FALLBACK_PLAY_SECONDS = 180

/** `null` for a song without a title, there is nothing to recommend or compare it by. */
fun UserSongView.toTrack(): Track? {
    val title = name?.takeIf { it.isNotBlank() } ?: return null
    return Track(
        id = songId,
        title = title,
        artists = artists,
        durationSeconds = duration?.inWholeSeconds?.toInt(),
    )
}

/** `null` for a song without a title. */
fun RemoteSong.toTrack(): Track? {
    val title = song.name?.takeIf { it.isNotBlank() } ?: return null
    return Track(
        id = song.id,
        title = title,
        artists = artists.mapNotNull { it.name?.takeIf { name -> name.isNotBlank() } },
        durationSeconds = song.duration?.inWholeSeconds?.toInt(),
    )
}

/**
 * The history keeps no time spent per play in this view, so a play counts as played in full, the
 * song's length. A skipped song is not told apart from a heard one until the history offers it.
 */
fun PeriodPlay.toListen(): Listen? {
    val track = song.toTrack() ?: return null
    return Listen(
        track = track,
        atMillis = playedAt.toEpochMilliseconds(),
        playedSeconds = track.durationSeconds ?: FALLBACK_PLAY_SECONDS,
    )
}
