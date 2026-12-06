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

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import kotlin.time.Duration

/**
 * The picture of a playlist: its own cover when it has one, else the covers of its songs as a
 * mosaic of four (one song gives one big cover, fewer than four repeat to fill the square).
 */
@Composable
internal fun PlaylistCoverImage(own: Uri?, songCovers: List<Uri>, size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
    ) {
        when {
            own != null -> Cover(own, Modifier.fillMaxSize())
            songCovers.isEmpty() -> Unit
            songCovers.size < 2 -> Cover(songCovers.first(), Modifier.fillMaxSize())
            else -> {
                val tiles = List(4) { songCovers[it % songCovers.size] }
                Column(Modifier.fillMaxSize()) {
                    tiles.chunked(2).forEach { pair ->
                        Row(Modifier.weight(1f)) {
                            pair.forEach { Cover(it, Modifier.weight(1f).fillMaxSize()) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Cover(uri: Uri, modifier: Modifier) {
    AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Crop, modifier = modifier)
}

/** `3:45`, or `1:02:10` from an hour on; `null` when the length is not known. */
internal fun formatDuration(duration: Duration?): String? {
    val total = duration?.inWholeSeconds?.takeIf { it > 0 } ?: return null
    val hours = total / 3600
    val minutes = total % 3600 / 60
    val seconds = total % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

/** `1h 47m 8s`, the whole length of a playlist. */
internal fun formatTotal(duration: Duration): String {
    val total = duration.inWholeSeconds.coerceAtLeast(0)
    val hours = total / 3600
    val minutes = total % 3600 / 60
    val seconds = total % 60
    return buildList {
        if (hours > 0) add("${hours}h")
        if (hours > 0 || minutes > 0) add("${minutes}m")
        add("${seconds}s")
    }.joinToString(" ")
}
