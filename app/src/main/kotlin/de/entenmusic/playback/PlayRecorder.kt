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
import de.entenmusic.debuglog.DebugLog // DEBUGLOG-TEMP
import me.knighthat.kreate3.database.repository.HistoryRepository
import me.knighthat.kreate3.database.repository.UserSongRepository
import kotlin.time.Duration.Companion.milliseconds

/**
 * Writes the plays of the player into the user's history, the source of the statistics and of what
 * the AI knows of the taste. A song heard for less than [MIN_PLAYED_MILLIS] is a skip, not a play,
 * and is not written. Radio is never written. A song that is not stored in the database is not written either, the
 * history only links to stored songs. A written song also gets a library entry, without it the history can't list it.
 */
class PlayRecorder(
    private val history: HistoryRepository,
    private val userSongs: UserSongRepository,
    private val scope: CoroutineScope,
    private val scrobbler: de.entenmusic.scrobble.ListenBrainzScrobbler? = null,
) {

    fun record(finished: PlayTimer.Finished?) {
        if (finished == null || finished.millis < MIN_PLAYED_MILLIS) return
        // Radio is no music of the library, its titles never count into the statistics
        if (RadioIds.isRadio(finished.songId)) return
        scrobbler?.scrobble(finished.songId, finished.millis)
        scope.launch {
            try {
                // The history is read through the user's library (a play of a song that is not in it
                // is never listed), so the song gets its library entry first, left as it is if it has one
                userSongs.update(finished.songId) { it }
                history.recordPlay(finished.songId, finished.millis.milliseconds)
                DebugLog.i("History", "recorded ${finished.songId} ${finished.millis} ms") // DEBUGLOG-TEMP
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.w(e, "PlayRecorder") { "Play of ${finished.songId} not recorded" }
                DebugLog.e("History", "NOT recorded ${finished.songId}: ${e.javaClass.simpleName}: ${e.message}") // DEBUGLOG-TEMP
            }
        }
    }

    companion object {
        const val MIN_PLAYED_MILLIS = 10_000L
    }
}
