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

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.entenmusic.R

/** The rows of the closed grid. */
private const val COLLAPSED_ROWS = 4

private val TILE_MIN_WIDTH = 150.dp
private const val MIN_COLUMNS = 2
private const val MAX_COLUMNS = 6

/**
 * What the closed grid shows: [rows] full rows, the top half genres, the bottom half moods, so
 * no row is left half empty.
 */
internal fun collapsedPicks(columns: Int, rows: Int = COLLAPSED_ROWS): List<HomeGenre> {
    val genreCells = columns * (rows / 2)
    return HomeGenres.GENRES.take(genreCells) + HomeGenres.MOODS_AND_THEMES.take(columns * rows - genreCells)
}

/**
 * Genres and moods as even tiles with a coloured bar at the side, like in Kreate: as many columns
 * as fit the width, four full rows with the genres on top and the moods below, the rest opens with
 * a tap.
 */
@Composable
internal fun GenreGrid(selected: HomeGenre?, onSelect: (HomeGenre) -> Unit) {
    var all by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val columns = (maxWidth / TILE_MIN_WIDTH).toInt().coerceIn(MIN_COLUMNS, MAX_COLUMNS)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val groups = if (all) listOf(HomeGenres.GENRES, HomeGenres.MOODS_AND_THEMES)
            else listOf(collapsedPicks(columns))
            groups.forEach { group ->
                group.chunked(columns).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        row.forEach { genre ->
                            Tile(genre, genre == selected, { onSelect(genre) }, Modifier.weight(1f))
                        }
                        // A short last row keeps the width of the tiles
                        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
            TextButton(onClick = { all = !all }) {
                Text(stringResource(if (all) R.string.home_genres_less else R.string.home_genres_more))
            }
        }
    }
}

@Composable
private fun Tile(genre: HomeGenre, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceVariant,
            )
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .fillMaxHeight()
                .width(6.dp)
                .background(Color(genre.color)),
        )
        Text(
            genre.label,
            modifier = Modifier.padding(horizontal = 12.dp),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
