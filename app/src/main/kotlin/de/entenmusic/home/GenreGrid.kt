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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.koin.compose.koinInject
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

private val TILE_WIDTH = 160.dp

/** The rows of the grid: genres and moods run on in one list, four rows high. */
private const val ROWS = 4

/** [list] spread over [ROWS] rows, one column after the other: the column [column] of it. */
internal fun columnOf(list: List<HomeGenre>, column: Int): List<HomeGenre?> =
    List(ROWS) { row -> list.getOrNull(column * ROWS + row) }

/** How many columns [list] takes. */
internal fun columnsOf(list: List<HomeGenre>): Int = (list.size + ROWS - 1) / ROWS

/**
 * Genres and moods as tiles with a coloured bar at the side, like in Kreate: one list (the genres,
 * then the ones the user added, then the moods and themes) in four rows. A column is filled
 * completely before the next one starts, so only the very last column can have gaps; scrolling to
 * the right shows all of them, nothing has to be opened.
 */
@Composable
internal fun GenreGrid(selected: HomeGenre?, onSelect: (HomeGenre) -> Unit) {
    // The genres the user added in the settings follow the genres of the app
    val custom by koinInject<CustomGenres>().genres.collectAsStateWithLifecycle()
    val all = HomeGenres.GENRES + custom + HomeGenres.MOODS_AND_THEMES
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        repeat(columnsOf(all)) { column ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                columnOf(all, column).forEach { genre ->
                    if (genre == null) Spacer(Modifier.width(TILE_WIDTH).height(TILE_HEIGHT))
                    else Tile(genre, genre == selected, { onSelect(genre) }, Modifier.width(TILE_WIDTH))
                }
            }
        }
    }
}

private val TILE_HEIGHT = 56.dp

@Composable
private fun Tile(genre: HomeGenre, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .height(TILE_HEIGHT)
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
