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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import de.entenmusic.playback.PlayerIcons
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.Canvas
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
                    ChartTile(list, list == current, { onPick(list) }, modifier)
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

/** The flag of a country chart, drawn here, or the icon of a genre chart, in the colour of the text. */
@Composable
private fun ChartTile(list: ChartList, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val color = Color(list.barColor())
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The bar at the side, then the flag or icon, then the name
        Box(Modifier.fillMaxHeight().width(6.dp).background(color))
        Spacer(Modifier.width(12.dp))
        ChartMark(list, color)
        Spacer(Modifier.width(10.dp))
        Text(list.label, modifier = Modifier.padding(end = 16.dp), style = MaterialTheme.typography.bodyLarge)
    }
}

/** The colour of the bar: the main colour of the flag, for a genre its own. */
private fun ChartList.barColor(): Long = when (this) {
    ChartList.DE, ChartList.ALBUMS_DE -> 0xFFFFCE00
    ChartList.AT -> 0xFFED2939
    ChartList.CH -> 0xFFDA291C
    ChartList.US -> 0xFF3C3B6E
    ChartList.POP -> 0xFFE91E63
    ChartList.ROCK -> 0xFFD32F2F
    ChartList.HIPHOP -> 0xFFFF9800
    ChartList.DANCE -> 0xFFAB47BC
    ChartList.ELECTRONIC -> 0xFF00ACC1
    ChartList.METAL -> 0xFF546E7A
    ChartList.INDIE -> 0xFF26A69A
    ChartList.RNB -> 0xFF7E57C2
    ChartList.COUNTRY -> 0xFF8D6E63
    ChartList.JAZZ -> 0xFF3F51B5
    ChartList.CLASSICAL -> 0xFFB8860B
    ChartList.REGGAE -> 0xFF43A047
}

@Composable
private fun ChartMark(list: ChartList, tint: Color) {
    val icon = when (list) {
        ChartList.POP -> PlayerIcons.Mic
        ChartList.ROCK -> PlayerIcons.Bolt
        ChartList.HIPHOP -> PlayerIcons.Headphones
        ChartList.DANCE -> PlayerIcons.Star
        ChartList.ELECTRONIC -> PlayerIcons.Leveling
        ChartList.METAL -> PlayerIcons.Flame
        ChartList.INDIE -> PlayerIcons.Album
        ChartList.RNB -> PlayerIcons.Heart
        ChartList.COUNTRY -> PlayerIcons.Terrain
        ChartList.JAZZ -> PlayerIcons.MusicNote
        ChartList.CLASSICAL -> PlayerIcons.LibraryMusic
        ChartList.REGGAE -> PlayerIcons.Palm
        else -> null
    }
    if (icon != null) Icon(icon, null, Modifier.size(22.dp), tint = tint)
    else Canvas(Modifier.size(width = 28.dp, height = 20.dp).clip(RoundedCornerShape(3.dp))) { drawFlag(list.code) }
}

/** A flag as simple shapes: stripes, the Swiss cross, the American stripes with their blue field. */
private fun DrawScope.drawFlag(code: String) {
    fun stripes(vararg colors: Long, horizontal: Boolean = true) = colors.forEachIndexed { i, c ->
        val n = colors.size
        if (horizontal) drawRect(Color(c), Offset(0f, size.height * i / n), Size(size.width, size.height / n + 1f))
        else drawRect(Color(c), Offset(size.width * i / n, 0f), Size(size.width / n + 1f, size.height))
    }
    when (code) {
        "de" -> stripes(0xFF000000, 0xFFDD0000, 0xFFFFCE00)
        "at" -> stripes(0xFFED2939, 0xFFFFFFFF, 0xFFED2939)
        "ch" -> {
            drawRect(Color(0xFFDA291C))
            val arm = size.height * 0.62f
            val thick = size.height * 0.2f
            drawRect(Color.White, Offset((size.width - arm) / 2, (size.height - thick) / 2), Size(arm, thick))
            drawRect(Color.White, Offset((size.width - thick) / 2, (size.height - arm) / 2), Size(thick, arm))
        }
        "us" -> {
            repeat(13) { i ->
                drawRect(
                    if (i % 2 == 0) Color(0xFFB22234) else Color.White,
                    Offset(0f, size.height * i / 13), Size(size.width, size.height / 13 + 1f),
                )
            }
            drawRect(Color(0xFF3C3B6E), Offset.Zero, Size(size.width * 0.42f, size.height * 7 / 13))
        }
        else -> drawRect(Color.Gray)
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
