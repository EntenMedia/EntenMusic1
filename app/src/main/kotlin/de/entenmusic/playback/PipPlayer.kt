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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import de.entenmusic.lyrics.LyricsRepository
import de.entenmusic.radio.RadioIds
import kotlinx.coroutines.delay
import me.knighthat.kreate3.lyrics.LyricsException
import me.knighthat.kreate3.lyrics.SyncedLyrics
import me.knighthat.kreate3.model.Origin
import org.koin.compose.koinInject

/**
 * What the small picture-in-picture window shows: the cover, dimmed, and over it the line that is
 * sung now (when the song has timed lyrics) or else title and artist.
 */
@Composable
fun PipPlayer() {
    val player = koinInject<PlayerConnection>()
    val lyricsRepo = koinInject<LyricsRepository>()
    val state by player.state.collectAsStateWithLifecycle()
    val id = state.mediaId
    val title = state.title
    val artist = state.artist.orEmpty()

    val lyrics by produceState<SyncedLyrics?>(null, id, title) {
        value = null
        if (id == null || title.isNullOrBlank() || RadioIds.isRadio(id)) return@produceState
        val artists = artist.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        value = try {
            lyricsRepo.find(id, SongIds.originOf(id), title, artists, player.progress().second)?.content as? SyncedLyrics
        } catch (_: LyricsException) {
            null
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
    }

    var position by remember { mutableStateOf(0L) }
    val timed = lyrics
    androidx.compose.runtime.LaunchedEffect(timed, state.isPlaying) {
        position = player.progress().first
        while (timed != null && state.isPlaying) {
            delay(PIP_TICK_MS)
            position = player.progress().first
        }
    }

    val line = timed?.lines
        ?.filter { !it.background && it.start.inWholeMilliseconds <= position }
        ?.maxByOrNull { it.start }
        ?.text?.takeIf { it.isNotBlank() }

    Box(Modifier.fillMaxSize().background(Color.Black), contentAlignment = Alignment.Center) {
        val cover = state.artwork ?: id?.takeIf { !RadioIds.isRadio(it) }?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
        AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().alpha(0.35f),
        )
        Text(
            text = line ?: listOf(title, artist).filter { !it.isNullOrBlank() }.joinToString("\n"),
            modifier = Modifier.padding(8.dp),
            color = Color.White,
            textAlign = TextAlign.Center,
            fontSize = if (line != null) 18.sp else 14.sp,
            maxLines = 4,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

private const val PIP_TICK_MS = 250L
