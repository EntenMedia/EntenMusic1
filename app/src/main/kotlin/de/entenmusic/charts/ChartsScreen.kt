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
package de.entenmusic.charts

import de.entenmusic.ui.BackButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.combinedClickable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import de.entenmusic.library.MenuSong
import de.entenmusic.library.SongMenuSheet
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.ui.rememberIsWide
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** The free charts of a country. A tap plays the song, if YouTube Music has it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ChartsScreen(onBack: () -> Unit, viewModel: ChartsViewModel = koinViewModel()) {
    val player = koinInject<PlayerConnection>()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val wide = rememberIsWide()
    var menuSong by remember { mutableStateOf<MenuSong?>(null) }

    val header: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BackButton(onBack)
            Text(
                stringResource(R.string.charts_title),
                modifier = Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
    val lists: @Composable () -> Unit = {
        ChartLists(state.list, vertical = wide, onPick = viewModel::load)
    }
    val details: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(if (state.list.albums) R.string.charts_source_albums else R.string.charts_source),
                style = MaterialTheme.typography.bodySmall)

            state.notice?.let { NoticeText(it, viewModel::noticeShown) }
            state.saving?.let { (done, total) ->
                Text(pluralStringResource(R.plurals.charts_saving, total, done, total))
            }
            if (state.entries.isNotEmpty() && !state.list.albums) {
                OutlinedButton(enabled = state.saving == null, onClick = viewModel::saveAsPlaylist) {
                    Text(stringResource(R.string.charts_save))
                }
            }
        }
    }
    val entries: @Composable (Modifier) -> Unit = { modifier ->
        when {
            state.loading -> Text(stringResource(R.string.charts_loading))
            state.error != null -> Text(
                stringResource(R.string.charts_failed, state.error.orEmpty()),
                color = MaterialTheme.colorScheme.error,
            )

            else -> LazyColumn(modifier = modifier.fillMaxWidth()) {
                itemsIndexed(state.entries, key = { _, entry -> entry.rank }) { index, entry ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onLongClick = {
                                    // The menu works on a song of YouTube Music, so it is looked up first
                                    if (!state.list.albums) viewModel.menuSong(entry) { menuSong = it }
                                },
                            ) {
                                if (state.list.albums) viewModel.playAlbum(entry) { player.play(it, 0) }
                                else viewModel.playFrom(index, player)
                            }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${entry.rank}", modifier = Modifier.padding(end = 12.dp))
                        AsyncImage(
                            model = entry.artwork,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .size(52.dp)
                                .clip(RoundedCornerShape(6.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.title, maxLines = 1)
                            Text(
                                entry.artist,
                                maxLines = 1,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (state.list.albums) {
                            TextButton(
                                enabled = state.saving == null,
                                onClick = { viewModel.saveAlbum(entry) },
                            ) { Text(stringResource(R.string.charts_save_album)) }
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }

    menuSong?.let { SongMenuSheet(it, onDismiss = { menuSong = null }) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (wide) {
            // The choice of the chart on the left, the chart on the right, both scroll on their own
            Row(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    header()
                    lists()
                    details()
                }
                Column(modifier = Modifier.weight(2f)) { entries(Modifier.weight(1f)) }
            }
        } else {
            Column(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                header()
                lists()
                details()
                entries(Modifier.weight(1f))
            }
        }
    }
}

/**
 * The charts to choose from in two layers like the home screen: the top 100 of the countries
 * above, the other charts (albums, more to come) below. Each layer scrolls sideways, or stands
 * one below the other when wide.
 */
@Composable
private fun ChartLists(current: ChartList, vertical: Boolean, onPick: (ChartList) -> Unit) {
    val layers = listOf(
        R.string.charts_layer_songs to ChartList.entries.filter { !it.albums && it.genre == null },
        R.string.charts_layer_more to ChartList.entries.filter { it.albums },
        R.string.charts_layer_genres to ChartList.entries.filter { it.genre != null },
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        layers.forEach { (title, lists) ->
            Text(
                stringResource(title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
            val buttons: @Composable () -> Unit = {
                lists.forEach { list ->
                    val modifier = if (vertical) Modifier.fillMaxWidth() else Modifier
                    // The flag or symbol first, then the name
                    val content: @Composable () -> Unit = {
                        Text(list.symbol, fontSize = 22.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(list.label)
                    }
                    if (list == current) Button(onClick = {}, modifier = modifier, content = { content() })
                    else OutlinedButton(onClick = { onPick(list) }, modifier = modifier, content = { content() })
                }
            }
            if (vertical) Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { buttons() }
            else Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) { buttons() }
        }
    }
}

@Composable
private fun NoticeText(notice: Notice, onShown: () -> Unit) {
    val text = when (notice) {
        is Notice.NotFound -> stringResource(R.string.charts_not_found, notice.entry.title, notice.entry.artist)
        is Notice.Failed -> stringResource(R.string.charts_failed, notice.reason.orEmpty())
        is Notice.Saved -> {
            val base = pluralStringResource(
                R.plurals.charts_saved, notice.total, notice.name, notice.found, notice.total
            )
            if (notice.missing.isEmpty()) base
            else base + " " + stringResource(R.string.charts_missing, notice.missing.joinToString(", "))
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.tertiary)
        TextButton(onClick = onShown) { Text(stringResource(R.string.action_ok)) }
    }
}
