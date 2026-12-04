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
package de.entenmusic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import android.app.TimePickerDialog
import android.os.SystemClock
import java.util.Calendar
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import de.entenmusic.audio.AudioSettings
import de.entenmusic.audio.DataSaver
import de.entenmusic.audio.EqPreset
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import de.entenmusic.audio.OutputPicker
import de.entenmusic.audio.SongFade
import de.entenmusic.home.HomeFeed
import de.entenmusic.library.AddResult
import de.entenmusic.library.NamePlaylistDialog
import de.entenmusic.library.PlaylistsViewModel
import de.entenmusic.library.SongStore
import de.entenmusic.playback.PlayableSong
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.playback.PlayerState
import de.entenmusic.playback.Repeat
import de.entenmusic.playback.SleepTimer
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.provider.youtube.YouTubeItem
import me.knighthat.kreate3.provider.youtube.YouTubeSearchFilter
import me.knighthat.kreate3.provider.youtube.YouTubeAccountState
import me.knighthat.kreate3.provider.youtube.YouTubeAccountStore
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import de.entenmusic.ai.DUPLICATE_MESSAGE

private class NavItem(val label: Int, val onClick: () -> Unit, val primary: Boolean)

private class Hit(val playable: PlayableSong, val remote: RemoteSong)

private sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Done(val songs: List<Hit>) : SearchState
    data class Failed(val reason: String?) : SearchState
}

/**
 * The first screen: shows that the taken over YouTube module is wired up. It reads the real
 * account state and runs a real search, nothing here is made up. It is replaced by the home
 * screen in step 6.
 */
@Composable
fun StatusScreen(
    onOpenAccount: () -> Unit,
    onOpenPlaylists: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenCharts: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenEnte: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenAlarm: () -> Unit,
    onOpenPlayer: () -> Unit,
    onOpenSmartHome: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
) {
    val accounts = koinInject<YouTubeAccountStore>()
    val provider = koinInject<YouTubeProvider>()
    val player = koinInject<PlayerConnection>()
    val playerState by player.state.collectAsStateWithLifecycle()
    val songStore = koinInject<SongStore>()
    val playlistsModel = koinViewModel<PlaylistsViewModel>()
    val playlists by playlistsModel.list.collectAsStateWithLifecycle()
    var adding by remember { mutableStateOf<RemoteSong?>(null) }
    var creating by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    val resources = androidx.compose.ui.platform.LocalResources.current
    val account by accounts.state.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val firstFocus = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var search by remember { mutableStateOf<SearchState>(SearchState.Idle) }

    val tv = remember { isTelevision(context) }
    val nav = listOf(
        NavItem(R.string.ente_title, onOpenEnte, true),
        NavItem(R.string.account_title, onOpenAccount, false),
        NavItem(R.string.playlists_open, onOpenPlaylists, false),
        NavItem(R.string.radio_title, onOpenRadio, false),
        NavItem(R.string.charts_title, onOpenCharts, false),
        NavItem(R.string.import_title, onOpenImport, false),
        NavItem(R.string.update_title, onOpenUpdate, false),
        NavItem(R.string.backup_title, onOpenBackup, false),
        NavItem(R.string.alarm_title, onOpenAlarm, false),
        NavItem(R.string.smarthome_title, onOpenSmartHome, false),
        NavItem(R.string.profiles_title, onOpenProfiles, false),
    )
    val body: @Composable ColumnScope.() -> Unit = {
        notice?.let { Text(it, color = MaterialTheme.colorScheme.tertiary) }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    // An emptied field brings the home offers back
                    if (it.isBlank()) search = SearchState.Idle
                },
                modifier = Modifier.weight(1f),
                singleLine = true,
                label = { Text(stringResource(R.string.search_label)) },
            )
            Button(
                enabled = query.isNotBlank() && search !is SearchState.Loading,
                onClick = {
                    val text = query.trim()
                    scope.launch {
                        search = SearchState.Loading
                        search = try {
                            SearchState.Done(
                                provider.search(text, YouTubeSearchFilter.SONGS).items
                                    .filterIsInstance<YouTubeItem.SongItem>()
                                    .map { item ->
                                        Hit(
                                            PlayableSong(
                                                id = item.song.song.id,
                                                title = item.song.song.name ?: item.song.song.id,
                                                artists = item.song.artists.mapNotNull { it.name },
                                            ),
                                            item.song,
                                        )
                                    }
                            )
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            SearchState.Failed(e.message)
                        }
                    }
                },
            ) {
                Text(stringResource(R.string.search_button))
            }
        }

        when (val state = search) {
            SearchState.Idle -> HomeFeed(
                playlists = playlists,
                onOpenPlaylist = onOpenPlaylist,
                modifier = Modifier.fillMaxWidth().weight(1f),
            )
            SearchState.Loading -> Text(stringResource(R.string.search_loading))
            is SearchState.Failed -> Text(
                text = stringResource(R.string.search_failed, state.reason.orEmpty()),
                color = MaterialTheme.colorScheme.error,
            )

            is SearchState.Done ->
                if (state.songs.isEmpty())
                    Text(stringResource(R.string.search_empty))
                else
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        itemsIndexed(state.songs, key = { _, hit -> hit.playable.id }) { index, hit ->
                            val song = hit.playable
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        // The history links to stored songs, so they are
                                        // stored before they play
                                        scope.launch {
                                            state.songs.forEach { runCatching { songStore.store(it.remote) } }
                                        }
                                        player.play(state.songs.map { it.playable }, index)
                                    }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(song.title, style = MaterialTheme.typography.bodyLarge)
                                Text(
                                    song.artists.joinToString(", "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            OutlinedButton(onClick = {
                                notice = null
                                adding = hit.remote
                            }) { Text(stringResource(R.string.playlist_add)) }
                            }
                            HorizontalDivider()
                        }
                    }
        }

        if (playerState.hasMedia) MiniPlayer(playerState, player, onOpenPlayer)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (tv) {
            // Seen from the couch: the sections as a column on the left, which the remote's up and
            // down reaches one after the other, search and player on the right
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .width(220.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
                Text(
                    text = accountText(account),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                    nav.forEachIndexed { index, item ->
                        val modifier = Modifier.fillMaxWidth()
                        // The first section has the focus when the screen opens
                        val first = if (index == 0) modifier.focusRequester(firstFocus) else modifier
                        if (item.primary) Button(onClick = item.onClick, modifier = first) { Text(stringResource(item.label)) }
                        else OutlinedButton(onClick = item.onClick, modifier = first) { Text(stringResource(item.label)) }
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(12.dp), content = body)
            }
            LaunchedEffect(Unit) { runCatching { firstFocus.requestFocus() } }
        } else {
            Column(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = accountText(account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    nav.forEach { item ->
                        if (item.primary) Button(onClick = item.onClick) { Text(stringResource(item.label)) }
                        else OutlinedButton(onClick = item.onClick) { Text(stringResource(item.label)) }
                    }
                }
                body()
            }
        }
    }

    adding?.let { song ->
        AlertDialog(
            onDismissRequest = { adding = null },
            title = { Text(stringResource(R.string.playlist_add_title)) },
            text = {
                Column {
                    TextButton(onClick = { creating = true }) {
                        Text(stringResource(R.string.playlist_new))
                    }
                    playlists.forEach { playlist ->
                        TextButton(onClick = {
                            adding = null
                            scope.launch {
                                notice = when (val result = playlistsModel.add(playlist, song)) {
                                    is AddResult.Added ->
                                        resources.getString(R.string.playlist_added, result.playlistName)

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
                TextButton(onClick = { adding = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        )
    }
    if (creating) NamePlaylistDialog(
        onDismiss = { creating = false },
        onCreate = {
            playlistsModel.create(it)
            creating = false
        },
    )
}

@Composable
private fun MiniPlayer(state: PlayerState, player: PlayerConnection, onOpen: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        MiniPlayerControls(state, player, onOpen)
        Row(verticalAlignment = Alignment.CenterVertically) {
            SleepControl(state.sleepEndsAt, player::setSleepTimer)
            SoundControl()
            OutputControl()
        }
    }
}

@Composable
private fun MiniPlayerControls(state: PlayerState, player: PlayerConnection, onOpen: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // A tap on the song opens the player with the cover and the lyrics
            Column(modifier = Modifier.weight(1f).clickable(onClick = onOpen)) {
                Text(state.title.orEmpty(), maxLines = 1, style = MaterialTheme.typography.bodyLarge)
                Text(
                    text = if (state.error != null)
                        stringResource(R.string.player_error, state.error)
                    else
                        state.artist.orEmpty(),
                    maxLines = 1,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (state.error != null) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = player::toggleShuffle) {
                Text(
                    stringResource(R.string.player_shuffle),
                    color = if (state.shuffle) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            TextButton(onClick = player::cycleRepeat) {
                Text(
                    stringResource(
                        when (state.repeat) {
                            Repeat.OFF -> R.string.player_repeat_off
                            Repeat.ALL -> R.string.player_repeat_all
                            Repeat.ONCE -> R.string.player_repeat_once
                            Repeat.ONE -> R.string.player_repeat_one
                        }
                    ),
                    color = if (state.repeat != Repeat.OFF) MaterialTheme.colorScheme.secondary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            OutlinedButton(onClick = player::previous, enabled = state.hasPrevious) {
                Text(stringResource(R.string.player_previous))
            }
            Button(onClick = player::togglePlayback) {
                Text(
                    stringResource(
                        if (state.isPlaying) R.string.player_pause else R.string.player_play
                    )
                )
            }
            OutlinedButton(onClick = player::next, enabled = state.hasNext) {
                Text(stringResource(R.string.player_next))
            }
        }
    }
}

@Composable
private fun accountText(state: YouTubeAccountState): String =
    when (state) {
        YouTubeAccountState.SignedOut -> stringResource(R.string.account_signed_out)
        YouTubeAccountState.Checking -> stringResource(R.string.account_checking)
        is YouTubeAccountState.SignedIn ->
            stringResource(R.string.account_signed_in, state.account.name)

        YouTubeAccountState.Ended -> stringResource(R.string.account_ended)
        is YouTubeAccountState.Failed ->
            stringResource(R.string.account_failed, state.reason.orEmpty())
    }

private val SLEEP_MINUTES = listOf(5, 15, 30, 45, 60)

/** The moon: sets the sleep timer, and counts down while it runs. */
@Composable
private fun SleepControl(endsAt: Long, onSet: (Int) -> Unit) {
    val context = LocalContext.current
    var choosing by remember { mutableStateOf(false) }
    val remainingMs by produceState(0L, endsAt) {
        while (endsAt != 0L) {
            value = (endsAt - SystemClock.elapsedRealtime()).coerceAtLeast(0)
            delay(1_000)
        }
        value = 0
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { choosing = true }) {
            Text(
                "🌙",
                color = if (endsAt != 0L) MaterialTheme.colorScheme.secondary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (endsAt != 0L) {
            val seconds = remainingMs / 1_000
            Text(
                stringResource(R.string.sleep_remaining, seconds / 60, seconds % 60),
                style = MaterialTheme.typography.bodySmall,
            )
            if (remainingMs in 1..SleepTimer.WARNING_MS) {
                Text(
                    stringResource(R.string.sleep_warning),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }

    if (choosing) AlertDialog(
        onDismissRequest = { choosing = false },
        title = { Text(stringResource(R.string.sleep_title)) },
        text = {
            Column {
                SLEEP_MINUTES.forEach { minutes ->
                    TextButton(onClick = {
                        onSet(minutes)
                        choosing = false
                    }) { Text(pluralStringResource(R.plurals.sleep_minutes, minutes, minutes)) }
                }
                TextButton(onClick = {
                    choosing = false
                    // The platform's clock dialog, the timer ends when the clock shows the time
                    TimePickerDialog(context, { _, hour, minute ->
                        val now = Calendar.getInstance()
                        onSet(
                            SleepTimer.minutesUntil(
                                hour, minute,
                                now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), now.get(Calendar.SECOND),
                            )
                        )
                    }, 23, 0, true).show()
                }) { Text(stringResource(R.string.sleep_at_time)) }
                if (endsAt != 0L) TextButton(onClick = {
                    onSet(0)
                    choosing = false
                }) { Text(stringResource(R.string.sleep_off)) }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = { choosing = false }) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )
}

/** Where the sound goes: opens the system's choice of speaker, Bluetooth and cast devices. */
@Composable
private fun OutputControl() {
    val context = LocalContext.current
    val failed = stringResource(R.string.output_failed)
    TextButton(onClick = {
        if (!OutputPicker.open(context)) Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
    }) { Text(stringResource(R.string.output_title)) }
}

/** The sound: equalizer presets and the loudness leveling. */
@Composable
private fun SoundControl() {
    val settings = koinInject<AudioSettings>()
    val state by settings.state.collectAsStateWithLifecycle()
    var open by remember { mutableStateOf(false) }

    TextButton(onClick = { open = true }) { Text(stringResource(R.string.sound_title)) }

    if (open) AlertDialog(
        onDismissRequest = { open = false },
        title = { Text(stringResource(R.string.sound_title)) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.sound_loudness), modifier = Modifier.weight(1f))
                    Switch(checked = state.loudnessLeveling, onCheckedChange = settings::setLoudnessLeveling)
                }
                Text(stringResource(R.string.sound_data_saver), style = MaterialTheme.typography.bodyMedium)
                Row {
                    DataSaver.entries.forEach { mode ->
                        TextButton(onClick = { settings.setDataSaver(mode) }) {
                            Text(
                                stringResource(
                                    when (mode) {
                                        DataSaver.OFF -> R.string.sound_data_off
                                        DataSaver.METERED -> R.string.sound_data_metered
                                        DataSaver.ALWAYS -> R.string.sound_data_always
                                    }
                                ),
                                color = if (mode == state.dataSaver) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Text(stringResource(R.string.sound_fade), style = MaterialTheme.typography.bodyMedium)
                Row {
                    SongFade.CHOICES.forEach { seconds ->
                        TextButton(onClick = { settings.setFadeSeconds(seconds) }) {
                            Text(
                                if (seconds == 0) stringResource(R.string.sound_fade_off) else "$seconds s",
                                color = if (seconds == state.fadeSeconds) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.sound_equalizer), modifier = Modifier.weight(1f))
                    Switch(checked = state.equalizerEnabled, onCheckedChange = settings::setEqualizerEnabled)
                }
                if (state.equalizerEnabled) {
                    EqPreset.entries.forEach { preset ->
                        TextButton(onClick = { settings.setPreset(preset) }) {
                            Text(
                                preset.label,
                                color = if (preset == state.preset) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { open = false }) { Text(stringResource(R.string.action_ok)) } },
    )
}
