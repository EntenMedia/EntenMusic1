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

package de.entenmusic.recognition

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import de.entenmusic.R
import de.entenmusic.ui.BackButton
import org.koin.androidx.compose.koinViewModel

/** "Which song is this?": listens to the room and names the song, which can then be played. */
@Composable
fun RecognitionScreen(onBack: () -> Unit) {
    val model = koinViewModel<RecognitionViewModel>()
    val state by model.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var denied by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) model.listen()
    }
    val listenNow = {
        denied = false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            model.listen()
        } else {
            permission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(horizontal = 16.dp, vertical = 12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackButton(onBack)
                Text(
                    stringResource(R.string.recognize_title),
                    modifier = Modifier.padding(start = 8.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(
                stringResource(R.string.recognize_privacy),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (denied) Text(stringResource(R.string.recognize_denied), color = MaterialTheme.colorScheme.error)

            when (val current = state) {
                RecognitionViewModel.State.Idle -> Button(onClick = listenNow, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.recognize_start))
                }

                is RecognitionViewModel.State.Listening -> {
                    Text(stringResource(R.string.recognize_listening), style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { (current.seconds + 1f) / RecognitionViewModel.LISTEN_SECONDS },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedButton(onClick = model::cancel, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.action_cancel))
                    }
                }

                RecognitionViewModel.State.Working -> {
                    Text(stringResource(R.string.recognize_working), style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }

                is RecognitionViewModel.State.Found -> {
                    val song = current.song
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AsyncImage(
                            model = song.cover?.toString(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(200.dp),
                        )
                        Text(song.title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                        Text(song.artist, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                        song.album?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        current.note?.let {
                            Text(
                                if (it == RecognitionViewModel.NOT_ON_YOUTUBE) stringResource(R.string.recognize_not_on_youtube) else it,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                    Button(onClick = { model.play(song) }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.recognize_play))
                    }
                    OutlinedButton(onClick = { model.reset(); listenNow() }, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.recognize_again))
                    }
                }

                RecognitionViewModel.State.NothingFound -> {
                    Text(stringResource(R.string.recognize_nothing), color = MaterialTheme.colorScheme.error)
                    Button(onClick = listenNow, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.recognize_again))
                    }
                }

                is RecognitionViewModel.State.Failed -> {
                    Text(stringResource(R.string.recognize_failed, current.reason), color = MaterialTheme.colorScheme.error)
                    Button(onClick = listenNow, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.recognize_again))
                    }
                }
            }
        }
    }
}
