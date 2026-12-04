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
package de.entenmusic.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import de.entenmusic.R
import de.entenmusic.ente.EnteViewModel
import de.entenmusic.playback.PlayerConnection
import me.knighthat.kreate3.database.model.UserPlaylist
import org.koin.androidx.compose.koinViewModel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * What the home screen shows while nothing is searched: the user's own playlists, playlists for
 * the season and the rows of YouTube Music's home page (new releases, quick picks and the like).
 */
@Composable
fun HomeFeed(
    playlists: List<UserPlaylist>,
    onOpenPlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
    ente: EnteViewModel = koinViewModel(),
) {
    val player = koinInject<PlayerConnection>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val enteState by ente.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val rows = remember(state.seasonal, state.rows) { state.seasonal + state.rows }

    LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        state.notice?.let { text ->
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(text, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
                    TextButton(onClick = viewModel::noticeShown) { Text(stringResource(R.string.action_ok)) }
                }
            }
        }

        if (playlists.isNotEmpty()) item {
            RowOfCards(stringResource(R.string.home_my_playlists)) {
                items(playlists, key = { it.id }) { playlist ->
                    Card(playlist.name, null, playlist.thumbnail?.toString()) { onOpenPlaylist(playlist.id) }
                }
            }
        }

        // Only when the Ente has a listening history to go by, otherwise there is nothing to recommend
        if (enteState.recommendations.isNotEmpty()) item {
            RowOfCards(stringResource(R.string.home_ente)) {
                items(enteState.recommendations, key = { it.id }) { track ->
                    Card(
                        track.title,
                        track.artists.joinToString(", ").ifBlank { null },
                        "https://i.ytimg.com/vi/${track.id}/hqdefault.jpg",
                    ) {
                        scope.launch { ente.playable(track)?.let { player.play(listOf(it), 0) } }
                    }
                }
            }
        }

        rows.forEach { row ->
            item {
                RowOfCards(row.title) {
                    items(row.cards, key = { it.key }) { card ->
                        Card(card.title, card.subtitle, card.image?.toString()) {
                            viewModel.play(card.action) { player.play(it, 0) }
                        }
                    }
                }
            }
        }

        if (state.loading) item { Text(stringResource(R.string.home_loading)) }
        state.error?.let { reason ->
            item {
                Column {
                    Text(stringResource(R.string.home_failed, reason), color = MaterialTheme.colorScheme.error)
                    OutlinedButton(onClick = viewModel::load) { Text(stringResource(R.string.home_retry)) }
                }
            }
        }
        if (!state.loading && state.error == null && state.rows.isEmpty() && state.seasonal.isEmpty()) item {
            Column {
                Text(stringResource(R.string.home_empty))
                OutlinedButton(onClick = viewModel::load) { Text(stringResource(R.string.home_retry)) }
            }
        }
    }
}

@Composable
private fun RowOfCards(title: String, content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
    }
}

@Composable
private fun Card(title: String, subtitle: String?, image: String?, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .width(140.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        AsyncImage(
            model = image,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(140.dp)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(8.dp)),
        )
        Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
        subtitle?.let {
            Text(
                it,
                modifier = Modifier.padding(bottom = 4.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
