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

package de.entenmusic.recognition

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.playback.VoiceSearch
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Listening to the room for a song and playing what was named. */
class RecognitionViewModel(
    private val recognizer: SongRecognizer,
    private val voice: VoiceSearch,
    private val player: PlayerConnection,
) : ViewModel() {

    sealed interface State {
        data object Idle : State
        data class Listening(val seconds: Int) : State
        data object Working : State
        data class Found(val song: RecognizedSong, val note: String? = null) : State
        data object NothingFound : State
        data class Failed(val reason: String) : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()
    private var job: Job? = null

    /** Listens for [LISTEN_SECONDS] seconds, then asks Shazam what it was. The permission must be given. */
    fun listen() {
        if (job?.isActive == true) return
        job = viewModelScope.launch {
            try {
                recognizer.start()
                for (second in 0 until LISTEN_SECONDS) {
                    _state.value = State.Listening(second)
                    delay(1.seconds)
                }
                _state.value = State.Working
                val song = recognizer.finish(LISTEN_SECONDS.seconds)
                _state.value = if (song != null) State.Found(song) else State.NothingFound
            } catch (e: CancellationException) {
                recognizer.cancel()
                throw e
            } catch (e: Exception) {
                recognizer.cancel()
                _state.value = State.Failed(e.message ?: e.javaClass.simpleName)
            }
        }
    }

    /** Stops listening, nothing is looked up. */
    fun cancel() {
        job?.cancel()
        recognizer.cancel()
        _state.value = State.Idle
    }

    fun reset() {
        if (job?.isActive != true) _state.value = State.Idle
    }

    /** Searches the named song on YouTube Music and plays it. */
    fun play(song: RecognizedSong) {
        viewModelScope.launch {
            try {
                val songs = voice.find(song.searchQuery)
                if (songs.isEmpty()) {
                    _state.value = State.Found(song, note = NOT_ON_YOUTUBE)
                } else {
                    player.play(songs, 0)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = State.Found(song, note = e.message ?: e.javaClass.simpleName)
            }
        }
    }

    override fun onCleared() {
        recognizer.cancel()
    }

    companion object {
        const val LISTEN_SECONDS = 10

        /** Marks that YouTube Music has no song for the name, the screen shows its own text. */
        const val NOT_ON_YOUTUBE = "not_on_youtube"
    }
}
