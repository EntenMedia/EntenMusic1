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
package de.entenmusic.importing

import de.entenmusic.ui.BackButton
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import coil3.compose.AsyncImage
import de.entenmusic.playback.PlayerIcons
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.koin.androidx.compose.koinViewModel
import java.io.Reader

private const val MAX_FILE_CHARS = 20_000_000

/** Playlist import from files: Spotify's data export, web API answers and CSV lists. */
@Composable
fun ImportScreen(onBack: () -> Unit, viewModel: ImportViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        uris.forEach { uri ->
            scope.launch {
                val name = displayName(context, uri)
                val text = withContext(Dispatchers.IO) { readText(context, uri) }
                if (text == null) viewModel.fileUnreadable(name) else viewModel.addFile(text, name)
            }
        }
    }

    state.manual?.let { ManualSearchDialog(it, viewModel) }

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
                    Text(
                        stringResource(R.string.import_title),
                        modifier = Modifier.padding(start = 12.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }
            item { Text(stringResource(R.string.import_help), style = MaterialTheme.typography.bodySmall) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(enabled = state.working == null, onClick = { picker.launch(arrayOf("*/*")) }) {
                        Text(stringResource(R.string.import_pick_files))
                    }
                    if (state.choices.isNotEmpty()) OutlinedButton(
                        enabled = state.working == null,
                        onClick = viewModel::clear,
                    ) { Text(stringResource(R.string.import_clear)) }
                }
            }
            state.message?.let { item { Text(it, color = MaterialTheme.colorScheme.error) } }

            itemsIndexed(state.choices) { index, choice ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = state.working == null) { viewModel.toggle(index) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = choice.selected,
                        enabled = state.working == null,
                        onCheckedChange = { viewModel.toggle(index) },
                    )
                    Text(
                        pluralStringResource(
                            R.plurals.import_choice, choice.playlist.tracks.size,
                            choice.playlist.name, choice.playlist.tracks.size
                        ),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            if (state.choices.any { it.selected }) item {
                Button(enabled = state.working == null, onClick = viewModel::import) {
                    Text(stringResource(R.string.import_start))
                }
            }
            state.working?.let { (name, done, total) ->
                item { Text(pluralStringResource(R.plurals.import_working, total, name, done, total)) }
            }
            itemsIndexed(state.reports) { reportIndex, report ->
                HorizontalDivider()
                Text(
                    pluralStringResource(R.plurals.import_report, report.total, report.name, report.found, report.total),
                    style = MaterialTheme.typography.titleSmall,
                )
                if (report.missing.isNotEmpty()) {
                    Text(stringResource(R.string.import_missing_title), style = MaterialTheme.typography.bodySmall)
                    report.missing.forEach { track ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                track.display(),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(onClick = { viewModel.startManual(reportIndex, track) }) {
                                Text(stringResource(R.string.import_search_manual))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The search by hand: a field to paste "Name Artist" into and the songs found to pick from. */
@Composable
private fun ManualSearchDialog(manual: ManualSearch, viewModel: ImportViewModel) {
    val player = org.koin.compose.koinInject<de.entenmusic.playback.PlayerConnection>()
    val playing by player.state.collectAsStateWithLifecycle()
    val ids = remember(manual.results) { manual.results.map { it.song.id }.toSet() }
    // A song listened into is stopped when the window is closed or a song is picked
    fun stopPreview() {
        if (playing.isPlaying && playing.mediaId in ids) player.togglePlayback()
    }
    AlertDialog(
        onDismissRequest = { stopPreview(); viewModel.closeManual() },
        title = { Text(stringResource(R.string.import_manual_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(manual.track.display(), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = manual.query,
                    onValueChange = viewModel::editManualQuery,
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.import_manual_hint)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.searchManual() }),
                )
                Button(enabled = !manual.busy && manual.query.isNotBlank(), onClick = viewModel::searchManual) {
                    Text(stringResource(R.string.import_manual_search))
                }
                if (manual.busy) CircularProgressIndicator()
                manual.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (manual.searched && manual.results.isEmpty() && manual.error == null && !manual.busy) {
                    Text(stringResource(R.string.import_manual_none))
                }
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(manual.results) { result ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { stopPreview(); viewModel.pickManual(result) }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(
                                model = result.song.thumbnail?.toString(),
                                contentDescription = null,
                                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(6.dp)),
                            )
                            Column(modifier = Modifier.padding(start = 12.dp).weight(1f)) {
                                Text(
                                    result.song.name.orEmpty(),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                Text(
                                    result.artists.mapNotNull { it.name }.joinToString(", "),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            // Listen into the song to see whether it is the one that is wanted
                            val active = playing.mediaId == result.song.id && playing.isPlaying
                            IconButton(onClick = {
                                if (playing.mediaId == result.song.id) player.togglePlayback()
                                else player.play(
                                    listOf(
                                        de.entenmusic.playback.PlayableSong(
                                            id = result.song.id,
                                            title = result.song.name ?: result.song.id,
                                            artists = result.artists.mapNotNull { it.name },
                                            artwork = result.song.thumbnail ?: result.album?.thumbnail,
                                        )
                                    ),
                                    0,
                                )
                            }) {
                                Icon(
                                    if (active) PlayerIcons.Pause else PlayerIcons.Play,
                                    stringResource(if (active) R.string.player_pause else R.string.import_manual_listen),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = { stopPreview(); viewModel.closeManual() }) { Text(stringResource(R.string.import_manual_close)) } },
    )
}

private fun displayName(context: Context, uri: Uri): String =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
        ?: uri.lastPathSegment
        ?: "Datei"

/** The text of the file, `null` when it can't be read or is over the limit. */
private fun readText(context: Context, uri: Uri): String? =
    try {
        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { readCapped(it) }
    } catch (_: Exception) {
        null
    }

private fun readCapped(reader: Reader): String? {
    val builder = StringBuilder()
    val buffer = CharArray(8192)
    while (true) {
        val read = reader.read(buffer)
        if (read < 0) return builder.toString()
        builder.append(buffer, 0, read)
        if (builder.length > MAX_FILE_CHARS) return null
    }
}
