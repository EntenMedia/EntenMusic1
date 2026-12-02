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

import co.touchlab.kermit.Logger
import de.entenmusic.radio.RadioIds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.repository.HistoryRepository
import kotlin.time.Duration.Companion.milliseconds

/**
 * Writes the plays of the player into the user's history, the source of the statistics and of what
 * the AI knows of the taste. A song heard for less than [MIN_PLAYED_MILLIS] is a skip, not a play,
 * and is not written. Radio is never written. A song that is not stored in the database is not written either, the
 * history only links to stored songs.
 */
class PlayRecorder(
    private val history: HistoryRepository,
    private val scope: CoroutineScope,
) {

    fun record(finished: PlayTimer.Finished?) {
        if (finished == null || finished.millis < MIN_PLAYED_MILLIS) return
        // Radio is no music of the library, its titles never count into the statistics
        if (RadioIds.isRadio(finished.songId)) return
        scope.launch {
            try {
                history.recordPlay(finished.songId, finished.millis.milliseconds)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w(e, "PlayRecorder") { "Play of ${finished.songId} not recorded" }
            }
        }
    }

    companion object {
        const val MIN_PLAYED_MILLIS = 10_000L
    }
}
