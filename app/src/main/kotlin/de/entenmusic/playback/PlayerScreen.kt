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

import de.entenmusic.debuglog.DebugLog // DEBUGLOG-TEMP
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import de.entenmusic.R
import de.entenmusic.ai.DUPLICATE_MESSAGE
import de.entenmusic.ai.Track
import de.entenmusic.ai.YouTubeCandidateSource
import de.entenmusic.ui.SleepControl
import de.entenmusic.library.AddResult
import de.entenmusic.library.PlaylistsViewModel
import de.entenmusic.download.SongDownloads
import de.entenmusic.lyrics.LrcLibClient
import de.entenmusic.lyrics.LrcLine
import de.entenmusic.lyrics.LrcParser
import de.entenmusic.radio.RadioIds
import de.entenmusic.ui.isTelevision
import de.entenmusic.ui.rememberIsWide
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.IOException
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

private sealed interface LyricsState {
    data object Hidden : LyricsState
    data object Loading : LyricsState
    data object None : LyricsState
    data class Found(val text: String, val credit: String?) : LyricsState

    /** Lyrics with a time for every line, the one sung now is highlighted. */
    data class Synced(val lines: List<LrcLine>, val credit: String?) : LyricsState
    data class Failed(val reason: String?) : LyricsState
}

/** What the button for similar songs shows. */
private sealed interface SimilarState {
    data object Loading : SimilarState
    data class Failed(val reason: String?) : SimilarState
    data class Found(val songs: List<Track>) : SimilarState
}

/**
 * The player in full: the cover, title and artist, a bar to seek, the controls, the song's lyrics
 * (only YouTube Music's own, plain) and adding the song to a playlist. Opened with a tap on the
 * small player of the home screen.
 */
@Composable
fun PlayerScreen(onBack: () -> Unit) {
    val player = koinInject<PlayerConnection>()
    val provider = koinInject<YouTubeProvider>()
    val lrclib = koinInject<LrcLibClient>()
    val settings = koinInject<PlayerSettings>()
    val candidates = koinInject<YouTubeCandidateSource>()
    var openOnPlay by remember { mutableStateOf(settings.openOnPlay) }
    val playlistsModel = koinViewModel<PlaylistsViewModel>()
    val playlists by playlistsModel.list.collectAsStateWithLifecycle()
    val state by player.state.collectAsStateWithLifecycle()
    val downloads = koinInject<SongDownloads>()
    val downloadState by downloads.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()

    val id = state.mediaId
    val radio = RadioIds.isRadio(id)
    var showLyrics by remember { mutableStateOf(false) }
    var lyrics by remember(id) { mutableStateOf<LyricsState>(LyricsState.Hidden) }
    var adding by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var similar by remember(id) { mutableStateOf<SimilarState?>(null) }

    LaunchedEffect(id, showLyrics) {
        if (!showLyrics || id == null || radio) {
            lyrics = LyricsState.Hidden
            return@LaunchedEffect
        }
        lyrics = LyricsState.Loading
        lyrics = try {
            fromLrclib(lrclib, state.title, state.artist, player.progress().second)
                ?: provider.lyrics(id)?.let { LyricsState.Found(it.text, it.credit) }
                ?: LyricsState.None
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            LyricsState.Failed(e.message)
        }
    }

    // Where the song is, asked twice a second, but only while a song plays and the screen is in
    // front: a paused player or one in the background doesn't wake the processor for it
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val playing = state.isPlaying
    val progress by produceState(0L to 0L, id, playing) {
        value = player.progress()
        if (playing) lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                value = player.progress()
                delay(PROGRESS_MS)
            }
        }
    }
    var dragging by remember { mutableStateOf<Float?>(null) }

    val context = LocalContext.current
    val tv = remember { isTelevision(context) }
    val wide = rememberIsWide()
    val playFocus = remember { FocusRequester() }
    // On a television the remote starts on the play button
    LaunchedEffect(tv, state.hasMedia) { if (tv && state.hasMedia) runCatching { playFocus.requestFocus() } }
    // A song brings its cover, for the others YouTube's picture of the video is used
    val cover = state.artwork ?: id?.takeIf { !radio }?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
    val coverImage: @Composable () -> Unit = {
        AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .heightIn(max = if (wide) 420.dp else 320.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(16.dp)),
        )
    }
    val details: @Composable ColumnScope.() -> Unit = {
            Text(
                state.title.orEmpty(),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
                maxLines = 2,
            )
            val error = state.error
            Text(
                text = if (error != null) stringResource(R.string.player_error, error)
                else state.artist.orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = if (error != null) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val (position, length) = progress
            if (length > 0) {
                Slider(
                    value = dragging ?: position.toFloat(),
                    valueRange = 0f..length.toFloat(),
                    onValueChange = { dragging = it },
                    onValueChangeFinished = {
                        dragging?.let { player.seekTo(it.toLong()) }
                        dragging = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(clock((dragging ?: position.toFloat()).toLong()), style = MaterialTheme.typography.bodySmall)
                    Text(clock(length), style = MaterialTheme.typography.bodySmall)
                }
            }

            val active = MaterialTheme.colorScheme.secondary
            val idle = MaterialTheme.colorScheme.onSurfaceVariant
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerIcon(
                    PlayerIcons.Shuffle, stringResource(R.string.player_shuffle), player::toggleShuffle,
                    tint = if (state.shuffle) active else idle,
                )
                PlayerIcon(
                    PlayerIcons.Previous, stringResource(R.string.player_previous), player::previous,
                    enabled = state.hasPrevious,
                )
                FilledIconButton(
                    onClick = player::togglePlayback,
                    modifier = Modifier
                        .size(72.dp)
                        .focusRequester(playFocus),
                ) {
                    Icon(
                        if (state.isPlaying) PlayerIcons.Pause else PlayerIcons.Play,
                        stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play),
                        Modifier.size(40.dp),
                    )
                }
                PlayerIcon(
                    PlayerIcons.Next, stringResource(R.string.player_next), player::next,
                    enabled = state.hasNext,
                )
                PlayerIcon(
                    if (state.repeat == Repeat.ONE || state.repeat == Repeat.ONCE) PlayerIcons.RepeatOne
                    else PlayerIcons.Repeat,
                    stringResource(
                        when (state.repeat) {
                            Repeat.OFF -> R.string.player_repeat_off
                            Repeat.ALL -> R.string.player_repeat_all
                            Repeat.ONCE -> R.string.player_repeat_once
                            Repeat.ONE -> R.string.player_repeat_one
                        }
                    ),
                    player::cycleRepeat,
                    tint = when (state.repeat) {
                        Repeat.OFF -> idle
                        Repeat.ONCE -> MaterialTheme.colorScheme.tertiary
                        else -> active
                    },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerIcon(
                    PlayerIcons.PlaylistAdd, stringResource(R.string.playlist_add),
                    { notice = null; adding = true }, enabled = !radio,
                )
                val offline = id != null && id in downloadState.downloaded
                PlayerIcon(
                    if (offline) PlayerIcons.DownloadDone else PlayerIcons.Download,
                    stringResource(if (offline) R.string.download_song_remove else R.string.download_song),
                    {
                        if (id != null) {
                            if (offline) downloads.remove(listOf(id)) else downloads.download(listOf(id))
                        }
                    },
                    enabled = !radio && id != null,
                    tint = if (offline) active else null,
                )
                PlayerIcon(
                    PlayerIcons.Lyrics,
                    stringResource(if (showLyrics) R.string.player_lyrics_hide else R.string.player_lyrics),
                    { showLyrics = !showLyrics },
                    tint = if (showLyrics) active else null,
                )
                SleepControl(state.sleepEndsAt, player::setSleepTimer)
                PlayerIcon(
                    PlayerIcons.Similar, stringResource(R.string.player_similar),
                    {
                        val songId = id
                        if (songId != null) {
                            similar = SimilarState.Loading
                            scope.launch {
                                val started = System.nanoTime() // DEBUGLOG-TEMP
                                similar = try {
                                    val seed = Track(songId, state.title.orEmpty(), listOfNotNull(state.artist))
                                    SimilarState.Found(candidates.similarTo(seed, SIMILAR_COUNT)).also {
                                        DebugLog.i("Similar", "$songId: ${it.songs.size} songs in ${(System.nanoTime() - started) / 1_000_000} ms") // DEBUGLOG-TEMP
                                    }
                                } catch (e: CancellationException) {
                                    throw e
                                } catch (e: Exception) {
                                    DebugLog.e("Similar", "$songId failed: ${e.javaClass.simpleName}: ${e.message}") // DEBUGLOG-TEMP
                                    SimilarState.Failed(e.message)
                                }
                            }
                        }
                    },
                    enabled = !radio && id != null,
                )
            }
            downloadState.message?.let {
                Text(it, color = MaterialTheme.colorScheme.tertiary, textAlign = TextAlign.Center)
            }
            notice?.let { Text(it, color = MaterialTheme.colorScheme.tertiary, textAlign = TextAlign.Center) }

            if (showLyrics) {
                when (val shown = lyrics) {
                    LyricsState.Hidden ->
                        if (radio) Text(stringResource(R.string.player_lyrics_unavailable))

                    LyricsState.Loading -> Text(stringResource(R.string.player_lyrics_loading))
                    LyricsState.None -> Text(stringResource(R.string.player_lyrics_none))
                    is LyricsState.Failed -> Text(
                        stringResource(R.string.player_lyrics_failed, shown.reason.orEmpty()),
                        color = MaterialTheme.colorScheme.error,
                    )

                    is LyricsState.Synced -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val active = LrcParser.activeIndex(shown.lines, (dragging ?: position.toFloat()).toLong())
                        // The line before, the one sung now and the next ones
                        val from = (active - 1).coerceAtLeast(0)
                        shown.lines.subList(from, (active + 4).coerceAtMost(shown.lines.size)).forEachIndexed { offset, line ->
                            val current = from + offset == active
                            Text(
                                line.text.ifBlank { "♪" },
                                modifier = Modifier.padding(vertical = 2.dp),
                                textAlign = TextAlign.Center,
                                style = if (current) MaterialTheme.typography.titleLarge
                                else MaterialTheme.typography.bodyLarge,
                                color = if (current) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        shown.credit?.let {
                            Text(
                                it,
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    is LyricsState.Found -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(shown.text, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge)
                        shown.credit?.let {
                            Text(
                                it,
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                // On a television the two columns scroll on their own
                .then(if (wide) Modifier else Modifier.verticalScroll(rememberScrollState()))
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(PlayerIcons.Back, stringResource(R.string.action_back)) }
                Text(
                    stringResource(R.string.player_title),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Switch(checked = openOnPlay, onCheckedChange = {
                    openOnPlay = it
                    settings.openOnPlay = it
                })
                Text(stringResource(R.string.player_open_on_play), style = MaterialTheme.typography.bodyMedium)
            }

            if (!state.hasMedia) {
                Text(stringResource(R.string.player_nothing))
            } else if (wide) {
                // Cover on the left, everything else on the right, as the screen is wide
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        coverImage()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        content = details,
                    )
                }
            } else {
                coverImage()
                details()
            }
        }
    }


    similar?.let { shown ->
        AlertDialog(
            onDismissRequest = { similar = null },
            title = { Text(stringResource(R.string.player_similar)) },
            text = {
                when (shown) {
                    SimilarState.Loading -> Text(stringResource(R.string.player_similar_loading))
                    is SimilarState.Failed -> Text(
                        stringResource(R.string.player_similar_failed, shown.reason.orEmpty()),
                        color = MaterialTheme.colorScheme.error,
                    )
                    is SimilarState.Found ->
                        if (shown.songs.isEmpty()) Text(stringResource(R.string.player_similar_none))
                        else LazyColumn(modifier = Modifier.heightIn(max = 360.dp)) {
                            itemsIndexed(shown.songs, key = { _, track -> track.id }) { index, track ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            player.play(shown.songs.map(Track::toPlayable), index)
                                            similar = null
                                        }
                                        .padding(vertical = 8.dp),
                                ) {
                                    Text(track.title, maxLines = 1, style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        track.artists.joinToString(),
                                        maxLines = 1,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                }
            },
            confirmButton = {
                if (shown is SimilarState.Found && shown.songs.isNotEmpty()) {
                    TextButton(onClick = {
                        player.play(shown.songs.map(Track::toPlayable), 0)
                        similar = null
                    }) { Text(stringResource(R.string.player_similar_play_all)) }
                }
            },
            dismissButton = {
                TextButton(onClick = { similar = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    if (adding) AlertDialog(
        onDismissRequest = { adding = false },
        title = { Text(stringResource(R.string.playlist_add_title)) },
        text = {
            Column {
                if (playlists.isEmpty()) Text(stringResource(R.string.player_no_playlists))
                playlists.forEach { playlist ->
                    TextButton(onClick = {
                        adding = false
                        val songId = id ?: return@TextButton
                        scope.launch {
                            val song = try {
                                provider.songDetails(songId)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (_: Exception) {
                                null
                            }
                            notice = if (song == null) {
                                resources.getString(R.string.playlist_add_failed, songId)
                            } else when (val result = playlistsModel.add(playlist, song)) {
                                is AddResult.Added -> resources.getString(R.string.playlist_added, result.playlistName)
                                AddResult.Duplicate -> DUPLICATE_MESSAGE
                                is AddResult.Failed -> resources.getString(
                                    R.string.playlist_add_failed, result.reason.orEmpty()
                                )
                            }
                        }
                    }) { Text(playlist.name) }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { adding = false }) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}

private const val PROGRESS_MS = 500L
private const val SIMILAR_COUNT = 25

private fun Track.toPlayable() = PlayableSong(id = id, title = title, artists = artists)

/** A round icon button. [tint] `null` takes the colour of the button, grey when it is off. */
@Composable
private fun PlayerIcon(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
) {
    IconButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Icon(icon, description, tint = if (enabled) tint ?: LocalContentColor.current else LocalContentColor.current)
    }
}

/** LRCLIB's lyrics for the song, `null` when it has none or can't be reached (YouTube's are used then). */
private suspend fun fromLrclib(client: LrcLibClient, title: String?, artist: String?, lengthMs: Long): LyricsState? {
    if (title.isNullOrBlank() || artist.isNullOrBlank()) return null
    val found = try {
        client.find(title, artist.substringBefore(",").trim(), (lengthMs / 1000).toInt().takeIf { it > 0 })
    } catch (e: CancellationException) {
        throw e
    } catch (_: IOException) {
        null
    } ?: return null

    val lines = found.synced?.let(LrcParser::parse).orEmpty()
    return when {
        lines.isNotEmpty() -> LyricsState.Synced(lines, CREDIT)
        found.plain != null -> LyricsState.Found(found.plain, CREDIT)
        else -> null
    }
}

private const val CREDIT = "Quelle: LRCLIB"

private fun clock(ms: Long): String {
    val seconds = ms / 1000
    return "%d:%02d".format(seconds / 60, seconds % 60)
}
