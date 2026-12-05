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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.entenmusic.R

/** How many rows of picks show before "show all", no sideways scrolling. */
private const val COLLAPSED_ROWS = 4

/**
 * The genres, moods and themes as chips that wrap into rows, each with a coloured dot to find it
 * again. Four rows are shown, the rest opens with a tap.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun GenreGrid(selected: HomeGenre?, onSelect: (HomeGenre) -> Unit) {
    var all by remember { mutableStateOf(false) }
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        maxLines = if (all) Int.MAX_VALUE else COLLAPSED_ROWS,
    ) {
        HomeGenres.ALL.forEach { genre ->
            FilterChip(
                selected = selected == genre,
                onClick = { onSelect(genre) },
                label = { Text(genre.label) },
                leadingIcon = {
                    Box(
                        Modifier
                            .size(10.dp)
                            .background(Color(genre.color), CircleShape),
                    )
                },
            )
        }
    }
    TextButton(onClick = { all = !all }) {
        Text(stringResource(if (all) R.string.home_genres_less else R.string.home_genres_more))
    }
}
