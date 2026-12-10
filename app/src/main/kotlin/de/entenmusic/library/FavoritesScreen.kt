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

import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import de.entenmusic.playback.PlayableSong
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.playback.PlayerIcons
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** The favorites: cover, title, artist and length, in the order chosen, a tap plays from that song. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FavoritesScreen(onBack: () -> Unit, viewModel: FavoritesViewModel = koinViewModel()) {
    val player = koinInject<PlayerConnection>()
    val list by viewModel.list.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val disliked by viewModel.disliked.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { viewModel.refresh() }
    var menuSong by remember { mutableStateOf<MenuSong?>(null) }

    val playable = list.map {
        PlayableSong(it.songId, it.name ?: it.songId, it.artists, artwork = it.thumbnail)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        LazyColumn(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(PlayerIcons.Back, stringResource(R.string.action_back)) }
                    Icon(PlayerIcons.Heart, null, tint = MaterialTheme.colorScheme.error)
                    Text(
                        stringResource(R.string.favorites_title),
                        modifier = Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FavoriteSort.entries.forEach { order ->
                        FilterChip(
                            selected = sort == order,
                            onClick = { viewModel.sortBy(order) },
                            label = { Text(stringResource(sortLabel(order))) },
                        )
                    }
                }
            }
            error?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }
            if (list.isEmpty()) item { Text(stringResource(R.string.favorites_empty)) }
            itemsIndexed(list, key = { _, song -> song.songId }) { index, song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = { player.play(playable, index) },
                            onLongClick = { menuSong = MenuSong(song.songId, song.name ?: song.songId, song.artists, song.thumbnail) },
                        )
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AsyncImage(
                        model = song.thumbnail,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(6.dp)),
                    )
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                    ) {
                        Text(song.name ?: song.songId, maxLines = 1)
                        Text(
                            song.artists.joinToString(", "),
                            maxLines = 1,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    formatDuration(song.duration)?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    IconButton(onClick = { viewModel.toggle(song.songId, true) }) {
                        Icon(
                            PlayerIcons.Heart, stringResource(R.string.favorite_remove),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                HorizontalDivider()
            }
            if (disliked.isNotEmpty()) {
                item {
                    Text(
                        stringResource(R.string.disliked_title, disliked.size),
                        modifier = Modifier.padding(top = 16.dp),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                    Text(stringResource(R.string.disliked_hint), style = MaterialTheme.typography.bodySmall)
                }
                items(disliked, key = { "disliked-" + it.songId }) { song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                            Text(song.name ?: song.songId, maxLines = 1)
                            Text(
                                song.artists.joinToString(", "),
                                maxLines = 1,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        androidx.compose.material3.TextButton(onClick = { viewModel.dislike(song.songId, true) }) {
                            Text(stringResource(R.string.menu_undislike))
                        }
                    }
                }
            }
        }
    }
    menuSong?.let { SongMenuSheet(it, onDismiss = { menuSong = null; viewModel.refresh() }) }
}

private fun sortLabel(order: FavoriteSort): Int = when (order) {
    FavoriteSort.NEWEST -> R.string.favorites_sort_newest
    FavoriteSort.TITLE -> R.string.favorites_sort_title
    FavoriteSort.ARTIST -> R.string.favorites_sort_artist
    FavoriteSort.LENGTH -> R.string.favorites_sort_length
}
