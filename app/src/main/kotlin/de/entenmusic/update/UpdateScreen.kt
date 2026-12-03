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
package de.entenmusic.update

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import org.koin.androidx.compose.koinViewModel
import java.io.File

/** Looks for a newer release, downloads it, checks its SHA-256 and hands it to the installer. */
@Composable
fun UpdateScreen(onBack: () -> Unit, viewModel: UpdateViewModel = koinViewModel()) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                Text(
                    stringResource(R.string.update_title),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(stringResource(R.string.update_installed, state.installed))
            Text(stringResource(R.string.update_help), style = MaterialTheme.typography.bodySmall)

            Button(enabled = !state.busy, onClick = viewModel::check) {
                Text(stringResource(R.string.update_check))
            }
            if (state.busy) Text(stringResource(R.string.update_busy))

            when (val result = state.result) {
                is UpdateCheck.Available -> {
                    Text(
                        stringResource(R.string.update_available, result.release.tag),
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    if (result.release.notes.isNotBlank()) Text(result.release.notes, style = MaterialTheme.typography.bodySmall)
                    val ready = state.ready
                    if (ready == null) {
                        Button(enabled = !state.busy, onClick = viewModel::download) {
                            Text(stringResource(R.string.update_download))
                        }
                    } else {
                        Text(stringResource(R.string.update_verified))
                        Button(onClick = { install(context, ready) }) { Text(stringResource(R.string.update_install)) }
                    }
                }

                is UpdateCheck.UpToDate -> Text(stringResource(R.string.update_up_to_date, result.latest.toString()))
                UpdateCheck.NoPublicRelease -> Text(stringResource(R.string.update_none))
                UpdateCheck.Unusable -> Text(stringResource(R.string.update_unusable))
                null -> Unit
            }
            state.error?.let { Text(stringResource(R.string.update_failed, it), color = MaterialTheme.colorScheme.error) }
        }
    }
}

/**
 * Hands the checked file to Android's installer. Without the permission to install apps the
 * settings page for it opens first, and the button is tapped again after granting.
 */
private fun install(context: Context, file: File) {
    // Before Android 8 the permission is one setting for all apps and Android asks by itself
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        return
    }
    val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
    context.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    )
}
