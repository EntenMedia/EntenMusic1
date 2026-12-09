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

import de.entenmusic.library.SongMenuSheet
import de.entenmusic.library.MenuSong
import androidx.core.net.toUri
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.key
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PlayerScreen(onBack: () -> Unit) {
    val player = koinInject<PlayerConnection>()
    val provider = koinInject<YouTubeProvider>()
    val lrclib = koinInject<LrcLibClient>()
    val settings = koinInject<PlayerSettings>()
    val look by koinInject<PlayerStyleSettings>().style.collectAsStateWithLifecycle()
    val candidates = koinInject<YouTubeCandidateSource>()
    val audioSettings = koinInject<de.entenmusic.audio.AudioSettings>()
    val audio by audioSettings.state.collectAsStateWithLifecycle()
    var openOnPlay by remember { mutableStateOf(settings.openOnPlay) }
    val playlistsModel = koinViewModel<PlaylistsViewModel>()
    val favorites = koinViewModel<de.entenmusic.library.FavoritesViewModel>()
    var menuOpen by remember { mutableStateOf(false) }
    var equalizerOpen by remember { mutableStateOf(false) }
    val playlists by playlistsModel.list.collectAsStateWithLifecycle()
    val state by player.state.collectAsStateWithLifecycle()
    val downloads = koinInject<SongDownloads>()
    val downloadState by downloads.state.collectAsStateWithLifecycle()
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val songStore = koinInject<de.entenmusic.library.SongStore>()
    // The history links to stored songs: the songs of the list are stored first, then they play
    val playSimilar: (List<Track>, Int) -> Unit = { songs, start ->
        scope.launch {
            songs.forEach { track ->
                candidates.remoteSong(track.id)?.let { runCatching { songStore.store(it) } }
            }
            player.play(songs.map(Track::toPlayable), start)
        }
    }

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
    // Wiping the cover up plays the next song, down the one before, as in Kreate
    var swipe by remember { mutableFloatStateOf(0f) }
    val coverImage: @Composable () -> Unit = {
        val vinyl = look.layout == PlayerLayout.VINYL
        val spin by rememberSpin(vinyl && playing)
        if (look.layout != PlayerLayout.COMPACT) AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = (if (look.layout == PlayerLayout.POSTER) Modifier.fillMaxWidth()
            else Modifier.heightIn(max = if (wide) 420.dp else 380.dp))
                .aspectRatio(1f)
                .graphicsLayer {
                    translationY = swipe * 0.35f
                    if (vinyl) rotationZ = spin
                }
                .clip(look.layout.coverShape())
                .then(if (vinyl) Modifier.vinylGrooves() else Modifier)
                .pointerInput(id) {
                    val threshold = 72.dp.toPx()
                    detectVerticalDragGestures(
                        onDragStart = { swipe = 0f },
                        onDragEnd = {
                            if (swipe < -threshold) player.next() else if (swipe > threshold) player.previous()
                            swipe = 0f
                        },
                        onDragCancel = { swipe = 0f },
                    ) { _, dy -> swipe += dy }
                },
        )
    }
    val details: @Composable ColumnScope.() -> Unit = {
            val startAligned = look.layout == PlayerLayout.POSTER || look.layout == PlayerLayout.COMPACT
            val error = state.error
            val titleAndArtist: @Composable ColumnScope.() -> Unit = {
                Text(
                    state.title.orEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    style = if (look.layout == PlayerLayout.POSTER) MaterialTheme.typography.headlineSmall
                    else MaterialTheme.typography.titleLarge,
                    fontWeight = if (look.layout == PlayerLayout.POSTER) FontWeight.Bold else null,
                    textAlign = if (startAligned) TextAlign.Start else TextAlign.Center,
                    maxLines = 2,
                )
                Text(
                    text = if (error != null) stringResource(R.string.player_error, error)
                    else state.artist.orEmpty(),
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = if (startAligned) TextAlign.Start else TextAlign.Center,
                    color = if (error != null) MaterialTheme.colorScheme.error
                    else Color.White.copy(alpha = 0.7f),
                )
            }
            if (look.layout == PlayerLayout.COMPACT) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    AsyncImage(
                        model = cover,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(104.dp).clip(look.layout.coverShape()),
                    )
                    Column(modifier = Modifier.weight(1f), content = titleAndArtist)
                }
            } else titleAndArtist()

            val (position, length) = progress
            if (length > 0) {
                PlayerProgress(
                    style = look.progress,
                    value = dragging ?: position.toFloat(),
                    max = length.toFloat(),
                    seed = id.orEmpty(),
                    playing = playing,
                    waveform = Waveforms.of(id),
                    onScrub = { dragging = it },
                    onSeek = {
                        player.seekTo(it.toLong())
                        dragging = null
                    },
                )
                val shown = (dragging ?: position.toFloat()).toLong()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // Ten seconds back and forth, like the arrows beside the times in Kreate
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { player.seekBy(-SKIP_MS) }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (look.skipButtons) {
                            Icon(
                                PlayerIcons.Rewind, stringResource(R.string.player_rewind),
                                Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(Modifier.width(6.dp))
                        }
                        Text(clock(shown), style = MaterialTheme.typography.bodyMedium)
                    }
                    Text("-" + clock((length - shown).coerceAtLeast(0)), style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { player.seekBy(SKIP_MS) }
                            .padding(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(clock(length), style = MaterialTheme.typography.bodyMedium)
                        if (look.skipButtons) {
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                PlayerIcons.Forward, stringResource(R.string.player_forward),
                                Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }

            val active = MaterialTheme.colorScheme.secondary
            val idle = Color.White.copy(alpha = 0.6f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerIcon(
                    PlayerIcons.Previous, stringResource(R.string.player_previous), player::previous,
                    enabled = state.hasPrevious, iconSize = 36.dp,
                )
                PlayButton(
                    look.layout,
                    state.isPlaying,
                    stringResource(if (state.isPlaying) R.string.player_pause else R.string.player_play),
                    player::togglePlayback,
                    Modifier.focusRequester(playFocus),
                )
                PlayerIcon(
                    PlayerIcons.Next, stringResource(R.string.player_next), player::next,
                    enabled = state.hasNext, iconSize = 36.dp,
                )
            }

            val offline = id != null && id in downloadState.downloaded
            var direct by remember { mutableStateOf<PlayerControl?>(null) }
            // The buttons the user chose, in the order the user chose
            if (look.controls.isNotEmpty()) FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.Center,
            ) {
                look.controls.forEach { control ->
                    key(control) {
                        when (control) {
                            PlayerControl.SHUFFLE -> PlayerIcon(
                                PlayerIcons.Shuffle, stringResource(R.string.player_shuffle), player::toggleShuffle,
                                tint = if (state.shuffle) active else idle,
                            )

                            PlayerControl.REPEAT -> PlayerIcon(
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

                            PlayerControl.FAVORITE -> if (id != null && !RadioIds.isRadio(id)) {
                                val favorite by remember(id) { favorites.isFavorite(id) }.collectAsStateWithLifecycle(false)
                                PlayerIcon(
                                    if (favorite) PlayerIcons.Heart else PlayerIcons.HeartOutline,
                                    stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add),
                                    { favorites.toggle(id, favorite) },
                                    tint = if (favorite) MaterialTheme.colorScheme.error else null,
                                )
                            }

                            PlayerControl.PLAYLIST_ADD -> PlayerIcon(
                                PlayerIcons.PlaylistAdd, stringResource(R.string.playlist_add),
                                { notice = null; adding = true }, enabled = !radio,
                            )

                            PlayerControl.DOWNLOAD -> PlayerIcon(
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

                            PlayerControl.LYRICS -> PlayerIcon(
                                PlayerIcons.Lyrics,
                                stringResource(if (showLyrics) R.string.player_lyrics_hide else R.string.player_lyrics),
                                { showLyrics = !showLyrics },
                                tint = if (showLyrics) active else null,
                            )

                            PlayerControl.SLEEP -> SleepControl(state.sleepEndsAt, player::setSleepTimer)

                            PlayerControl.ENDLESS -> PlayerIcon(
                                PlayerIcons.Endless,
                                stringResource(R.string.sound_endless),
                                { audioSettings.setEndlessMix(!audio.endlessMix) },
                                tint = if (audio.endlessMix) active else null,
                            )

                            PlayerControl.NORMALIZE -> PlayerIcon(
                                PlayerIcons.Leveling,
                                stringResource(R.string.sound_loudness),
                                { audioSettings.setLoudnessLeveling(!audio.loudnessLeveling) },
                                tint = if (audio.loudnessLeveling) active else null,
                            )

                            PlayerControl.EQUALIZER -> {
                                PlayerIcon(
                                    PlayerIcons.Tune,
                                    stringResource(R.string.sound_equalizer),
                                    { equalizerOpen = true },
                                    tint = if (audio.equalizerEnabled && audio.equalizerAvailable) active else null,
                                )
                                if (equalizerOpen) de.entenmusic.audio.EqualizerDialog(audioSettings) { equalizerOpen = false }
                            }

                            PlayerControl.MORE -> if (id != null && !radio) {
                                PlayerIcon(PlayerIcons.More, stringResource(R.string.menu_more), { menuOpen = true })
                                if (menuOpen) SongMenuSheet(
                                    MenuSong(
                                        id,
                                        state.title.orEmpty(),
                                        state.artist.orEmpty().split(", ").filter { it.isNotBlank() },
                                        cover?.toUri(),
                                    ),
                                    onDismiss = { menuOpen = false },
                                )
                            }

                            PlayerControl.SIMILAR -> PlayerIcon(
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

                            // The entries of the "more" menu as buttons of their own; the menu does the work
                            else -> PlayerIcon(
                                control.icon(), stringResource(control.label()), { direct = control },
                                enabled = !radio && id != null && (control != PlayerControl.EXPORT || offline),
                            )
                        }
                        Unit
                    }
                }
            }
            val directAction = direct
            if (directAction != null && id != null) SongMenuSheet(
                MenuSong(
                    id,
                    state.title.orEmpty(),
                    state.artist.orEmpty().split(", ").filter { it.isNotBlank() },
                    cover?.toUri(),
                ),
                onDismiss = { direct = null },
                directAction = directAction,
            )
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

            if (look.upNext) UpNext(state.queue, state.queueIndex, player::skipTo, player::moveToNext)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Switch(checked = openOnPlay, onCheckedChange = {
                    openOnPlay = it
                    settings.openOnPlay = it
                })
                Text(stringResource(R.string.player_open_on_play), style = MaterialTheme.typography.bodyMedium)
            }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0E0E10)) {
      Box(modifier = Modifier.fillMaxSize()) {
        // The cover, blurred and darkened, fills the screen behind the player (the blur shows from Android 12)
        if (cover != null && look.blurredBackground) AsyncImage(
            model = cover,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(48.dp),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f)),
        )
        CompositionLocalProvider(LocalContentColor provides Color.White) {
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
                IconButton(onClick = onBack) { Icon(PlayerIcons.Collapse, stringResource(R.string.action_back)) }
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
                                val remote = candidates.remoteSong(track.id)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            playSimilar(shown.songs, index)
                                            similar = null
                                        }
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AsyncImage(
                                        model = remote?.song?.thumbnail ?: remote?.album?.thumbnail,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .padding(end = 12.dp)
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(track.title, maxLines = 1, style = MaterialTheme.typography.bodyLarge)
                                        Text(
                                            track.artists.joinToString(),
                                            maxLines = 1,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    track.durationSeconds?.takeIf { it > 0 }?.let {
                                        Text(
                                            "%d:%02d".format(it / 60, it % 60),
                                            modifier = Modifier.padding(start = 8.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                }
            },
            confirmButton = {
                if (shown is SimilarState.Found && shown.songs.isNotEmpty()) {
                    TextButton(onClick = {
                        playSimilar(shown.songs, 0)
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

private const val PROGRESS_MS = 150L
private const val SIMILAR_COUNT = 25
private const val SKIP_MS = 10_000L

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
    iconSize: Dp = 24.dp,
) {
    IconButton(onClick = onClick, modifier = modifier.size(iconSize + 24.dp), enabled = enabled) {
        Icon(
            icon, description, Modifier.size(iconSize),
            tint = if (enabled) tint ?: LocalContentColor.current else LocalContentColor.current,
        )
    }
}

/**
 * The songs that come next, one tap plays one of them, a long press marks one to be heard next:
 * it moves to the front of the strip. The strip under the controls, as in Kreate.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun UpNext(
    entries: List<QueueEntry>,
    currentIndex: Int,
    onPick: (Int) -> Unit,
    onMarkNext: (Int) -> Unit,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val marked = stringResource(R.string.player_marked_next)
    val next = entries.filter { it.index > currentIndex }
    if (next.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(R.string.player_up_next),
            style = MaterialTheme.typography.labelLarge,
            color = Color.White.copy(alpha = 0.7f),
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(next, key = { it.index }) { entry ->
                Row(
                    modifier = Modifier
                        .width(240.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .combinedClickable(
                            onClick = { onPick(entry.index) },
                            onLongClick = {
                                if (entry.index > currentIndex + 1) {
                                    onMarkNext(entry.index)
                                    android.widget.Toast.makeText(context, marked, android.widget.Toast.LENGTH_SHORT).show()
                                }
                            },
                        )
                        .padding(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // A station has no cover, a song has the frame of its video
                    if (!RadioIds.isRadio(entry.id)) {
                        AsyncImage(
                            model = "https://i.ytimg.com/vi/${entry.id}/default.jpg",
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Column {
                        Text(entry.title, maxLines = 2, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            entry.artist, maxLines = 1, style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                    }
                }
            }
        }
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
