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

import de.entenmusic.playback.PlayerIcons
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import de.entenmusic.ui.BackButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import de.entenmusic.R
import de.entenmusic.playback.PlayerConnection
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/**
 * A playlist or album of YouTube Music: the cover and the songs with their length first, a tap on
 * a song or on "Play" starts it. Opening the list plays nothing.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RemoteListScreen(
    kind: RemoteKind,
    id: String,
    title: String,
    image: String?,
    onBack: () -> Unit,
    viewModel: RemoteListViewModel = koinViewModel(),
) {
    val player = koinInject<PlayerConnection>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(kind, id) { viewModel.load(kind, id) }
    var menuSong by remember { mutableStateOf<MenuSong?>(null) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BackButton(onBack)
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    PlaylistCoverImage(image?.let(Uri::parse), emptyList(), 120.dp)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.secondary)
                        Button(
                            enabled = state.songs.isNotEmpty(),
                            onClick = { viewModel.playable { player.play(it, 0) } },
                        ) {
                            Icon(PlayerIcons.Play, null, Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.player_play))
                        }
                    }
                }
            }
            if (state.loading) item { Text(stringResource(R.string.home_loading)) }
            state.error?.let { reason ->
                item { Text(stringResource(R.string.home_failed, reason), color = MaterialTheme.colorScheme.error) }
            }
            if (!state.loading && state.error == null && state.songs.isEmpty()) {
                item { Text(stringResource(R.string.remote_list_empty)) }
            }
            itemsIndexed(state.songs, key = { index, song -> "$index:${song.song.id}" }) { index, remote ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { viewModel.playable { player.play(it, index) } },
                            onLongClick = {
                                menuSong = MenuSong(
                                    remote.song.id,
                                    remote.song.name ?: remote.song.id,
                                    remote.artists.mapNotNull { artist -> artist.name },
                                    remote.song.thumbnail ?: remote.album?.thumbnail,
                                )
                            },
                        )
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = remote.song.thumbnail ?: remote.album?.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(6.dp)),
                    )
                    Column(modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp)) {
                        Text(remote.song.name ?: remote.song.id, maxLines = 1)
                        Text(
                            remote.artists.mapNotNull { it.name }.joinToString(", "),
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    formatDuration(remote.song.duration)?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                HorizontalDivider()
            }
        }
    }
    menuSong?.let { SongMenuSheet(it, onDismiss = { menuSong = null }) }
}
