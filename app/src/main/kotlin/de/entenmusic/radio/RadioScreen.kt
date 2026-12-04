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
package de.entenmusic.radio

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import de.entenmusic.playback.PlayableSong
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.ui.rememberIsWide
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

/** The web radio stations: play, import from an address or a file, add by hand, remove. */
@Composable
fun RadioScreen(onBack: () -> Unit, viewModel: RadioViewModel = koinViewModel()) {
    val player = koinInject<PlayerConnection>()
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var address by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = try {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { readCapped(it) }
        } catch (_: Exception) {
            null
        }
        if (text == null || text.length > MAX_FILE_BYTES) viewModel.importText("") else viewModel.importText(text)
    }

    val playable = stations.map {
        // The station's own address is what plays, the player does not look it up
        PlayableSong(RadioIds.of(it.id), it.name, emptyList(), uri = it.url.toUri())
    }

    val wide = rememberIsWide()

    val header: @Composable () -> Unit = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
            Text(
                stringResource(R.string.radio_title),
                modifier = Modifier.padding(start = 12.dp),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
    val adding: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.radio_address)) },
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.radio_name_optional)) },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy && address.isNotBlank(), onClick = {
                    viewModel.importUrl(address)
                }) { Text(stringResource(R.string.radio_import_list)) }
                OutlinedButton(enabled = address.isNotBlank(), onClick = {
                    viewModel.add(name, address)
                }) { Text(stringResource(R.string.radio_add_station)) }
                OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) {
                    Text(stringResource(R.string.radio_import_file))
                }
            }
            message?.let { RadioMessageText(it, viewModel::messageShown) }
            Text(
                stringResource(R.string.radio_hls_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val list: @Composable (Modifier) -> Unit = { modifier ->
        LazyColumn(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (stations.isEmpty()) item { Text(stringResource(R.string.radio_empty)) }
            items(stations.size, key = { stations[it].id }) { index ->
                val station = stations[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { player.play(playable, index) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(station.name, modifier = Modifier.weight(1f), maxLines = 1)
                    TextButton(onClick = { viewModel.remove(station.id) }) { Text("✕") }
                }
                HorizontalDivider()
            }
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        if (wide) {
            // Adding on the left, the stations on the right, each scrolls on its own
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
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    header()
                    adding()
                }
                list(Modifier.weight(1f))
            }
        } else {
            Column(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                header()
                adding()
                list(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun RadioMessageText(message: RadioMessage, onShown: () -> Unit) {
    val text = when (message) {
        is RadioMessage.Added -> pluralStringResource(R.plurals.radio_added, message.count, message.count)
        RadioMessage.NothingFound -> stringResource(R.string.radio_nothing_found)
        RadioMessage.NotAnAddress -> stringResource(R.string.radio_not_an_address)
        RadioMessage.TooBig -> stringResource(R.string.radio_too_big)
        is RadioMessage.Failed -> stringResource(R.string.radio_failed, message.reason.orEmpty())
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text,
            modifier = Modifier.weight(1f),
            color = if (message is RadioMessage.Failed) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.tertiary,
        )
        TextButton(onClick = onShown) { Text(stringResource(R.string.action_ok)) }
    }
}

private const val MAX_FILE_BYTES = 1_000_000

/** Reads at most one character more than the limit, so a file over it is told from one at it. */
private fun readCapped(reader: java.io.Reader): String {
    val buffer = CharArray(MAX_FILE_BYTES + 1)
    var length = 0
    while (length < buffer.size) {
        val read = reader.read(buffer, length, buffer.size - length)
        if (read < 0) break
        length += read
    }
    return String(buffer, 0, length)
}
