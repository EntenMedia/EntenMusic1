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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import de.entenmusic.R
import de.entenmusic.playback.PlayableSong
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.ui.BackButton
import kotlinx.coroutines.delay
import me.knighthat.kreate3.database.model.UserSongView
import me.knighthat.kreate3.database.repository.UserSongRepository
import org.koin.compose.koinInject

/**
 * Searches the songs the user has in the library, whatever source they come from: title, artists
 * and album. It does not ask YouTube, that is the search of the home screen.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LibrarySearchScreen(onBack: () -> Unit) {
    val songs = koinInject<UserSongRepository>()
    val player = koinInject<PlayerConnection>()
    var query by remember { mutableStateOf("") }
    var hits by remember { mutableStateOf<List<UserSongView>>(emptyList()) }
    var menuSong by remember { mutableStateOf<MenuSong?>(null) }

    // Waits for a pause in typing, so each letter does not start a search
    LaunchedEffect(query) {
        if (query.isBlank()) {
            hits = emptyList()
        } else {
            delay(250)
            hits = try {
                songs.listSearch(query.trim()).filter { it.isAvailable }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    fun playable(song: UserSongView) = PlayableSong(
        id = song.songId,
        title = song.name ?: song.songId,
        artists = song.artists,
        artwork = song.thumbnail,
    )

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Text(
                    stringResource(R.string.library_search_title),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.library_search_hint)) },
            )
            if (query.isNotBlank() && hits.isEmpty()) Text(stringResource(R.string.library_search_none))
            LazyColumn {
                itemsIndexed(hits, key = { index, song -> "$index:${song.songId}" }) { index, song ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .combinedClickable(
                                onClick = { player.play(hits.map(::playable), index) },
                                onLongClick = {
                                    menuSong = MenuSong(song.songId, song.name ?: song.songId, song.artists, song.thumbnail)
                                },
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = song.thumbnail,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(6.dp)),
                        )
                        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(song.name ?: song.songId, maxLines = 1)
                            Text(
                                song.artists.joinToString(", "),
                                maxLines = 1,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
    menuSong?.let { SongMenuSheet(it, onDismiss = { menuSong = null }) }
}
