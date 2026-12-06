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
package de.entenmusic.library

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import de.entenmusic.download.SongDownloads
import de.entenmusic.playback.PlayableSong
import de.entenmusic.playback.PlayerConnection
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

/**
 * One playlist. The order is changed by dragging the ≡ handle or with the arrow buttons, a tap
 * plays from that song. At the end the AI's suggestions, which are only added when picked.
 */
@Composable
fun PlaylistDetailScreen(
    playlistId: Long,
    onBack: () -> Unit,
    viewModel: PlaylistDetailViewModel = koinViewModel(parameters = { parametersOf(playlistId) }),
) {
    val player = koinInject<PlayerConnection>()
    val playlist by viewModel.playlist.collectAsStateWithLifecycle()
    val entries by viewModel.entries.collectAsStateWithLifecycle()
    val suggestions by viewModel.suggestions.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val downloads = koinInject<SongDownloads>()
    val downloadState by downloads.state.collectAsStateWithLifecycle()

    val playable = entries.map {
        PlayableSong(it.song.id, it.song.name ?: it.song.id, it.artists)
    }

    val listState = rememberLazyListState()
    // The song being dragged and how far it is, it moves with the finger and is placed on release
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                    Text(
                        playlist?.name.orEmpty(),
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 12.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Button(
                        enabled = playable.isNotEmpty(),
                        onClick = { player.play(playable, 0) },
                    ) { Text(stringResource(R.string.player_play)) }
                }
            }
            item {
                // The songs of the playlist, one after the other; what is on the device stays there
                val ids = entries.map { it.song.id }
                val onDevice = ids.count { it in downloadState.downloaded }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            enabled = ids.isNotEmpty() && onDevice < ids.size,
                            onClick = { downloads.download(ids) },
                        ) { Text(stringResource(R.string.download_all)) }
                        if (downloadState.busy) {
                            TextButton(onClick = downloads::cancelAll) { Text(stringResource(R.string.download_stop)) }
                        }
                        if (onDevice > 0) {
                            TextButton(onClick = { downloads.remove(ids) }) {
                                Text(stringResource(R.string.download_remove_all))
                            }
                        }
                    }
                    if (ids.isNotEmpty()) Text(
                        "$onDevice / ${ids.size} " + stringResource(R.string.download_song_done),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (downloadState.busy) {
                        val total = downloadState.done + downloadState.failed + downloadState.queued + 1
                        Text(
                            stringResource(
                                R.string.download_progress,
                                downloadState.done + downloadState.failed + 1, total, downloadState.percent,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    } else if (downloadState.done + downloadState.failed > 0) {
                        Text(
                            stringResource(R.string.download_result, downloadState.done, downloadState.failed),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (downloadState.failed > 0) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    downloadState.message?.let { text ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
                            TextButton(onClick = downloads::messageShown) { Text(stringResource(R.string.action_ok)) }
                        }
                    }
                }
            }
            message?.let { text ->
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
                        TextButton(onClick = viewModel::messageShown) {
                            Text(stringResource(R.string.action_ok))
                        }
                    }
                }
            }
            if (entries.isEmpty()) item { Text(stringResource(R.string.playlist_empty)) }

            itemsIndexed(entries, key = { _, entry -> entry.song.id }) { index, entry ->
                val dragged = draggedId == entry.song.id
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (dragged) 1f else 0f)
                        .graphicsLayer { translationY = if (dragged) dragOffset else 0f }
                        .clickable { player.play(playable, index) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "≡",
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .pointerInput(entry.song.id, index, entries.size) {
                                detectDragGestures(
                                    onDragStart = {
                                        draggedId = entry.song.id
                                        dragOffset = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffset += amount.y
                                    },
                                    onDragEnd = {
                                        val height = listState.layoutInfo.visibleItemsInfo
                                            .firstOrNull { it.key == entry.song.id }?.size
                                        if (height != null && height > 0) {
                                            val places = (dragOffset / height).roundToInt()
                                                .coerceIn(-index, entries.lastIndex - index)
                                            if (places != 0) viewModel.move(entry.song.id, places)
                                        }
                                        draggedId = null
                                        dragOffset = 0f
                                    },
                                    onDragCancel = {
                                        draggedId = null
                                        dragOffset = 0f
                                    },
                                )
                            },
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            (if (entry.song.id in downloadState.downloaded) "⬇ " else "") +
                                (entry.song.name ?: entry.song.id),
                            maxLines = 1,
                        )
                        Text(
                            (listOf(entry.artists.joinToString(", ")) + listOfNotNull(formatDuration(entry.song.duration)))
                                .filter { it.isNotBlank() }.joinToString(" · "),
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(
                        enabled = index > 0,
                        onClick = { viewModel.move(entry.song.id, -1) },
                    ) { Text("▲") }
                    TextButton(
                        enabled = index < entries.lastIndex,
                        onClick = { viewModel.move(entry.song.id, 1) },
                    ) { Text("▼") }
                    TextButton(onClick = { viewModel.remove(entry.song.id) }) { Text("✕") }
                }
                HorizontalDivider()
            }

            item {
                Text(
                    stringResource(R.string.suggestions_title),
                    modifier = Modifier.padding(top = 16.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            when (val state = suggestions) {
                SuggestionsState.Idle -> item {
                    OutlinedButton(onClick = viewModel::suggest) {
                        Text(stringResource(R.string.suggestions_load))
                    }
                }

                SuggestionsState.Loading -> item { Text(stringResource(R.string.suggestions_loading)) }

                is SuggestionsState.Failed -> item {
                    Column {
                        Text(
                            stringResource(R.string.suggestions_failed, state.reason.orEmpty()),
                            color = MaterialTheme.colorScheme.error,
                        )
                        OutlinedButton(onClick = viewModel::suggest) {
                            Text(stringResource(R.string.suggestions_load))
                        }
                    }
                }

                is SuggestionsState.Ready -> {
                    items(state.tracks.size) { index ->
                        val track = state.tracks[index]
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(track.title, maxLines = 1)
                                Text(
                                    track.artists.joinToString(", "),
                                    maxLines = 1,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { viewModel.accept(track) }) { Text("＋") }
                            TextButton(onClick = { viewModel.reject(track) }) { Text("✕") }
                        }
                    }
                    if (state.shortfall > 0) item {
                        Text(
                            pluralStringResource(
                                R.plurals.suggestions_shortfall, state.shortfall, state.shortfall
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    item {
                        OutlinedButton(onClick = viewModel::suggest) {
                            Text(stringResource(R.string.suggestions_reload))
                        }
                    }
                }
            }
        }
    }
}
