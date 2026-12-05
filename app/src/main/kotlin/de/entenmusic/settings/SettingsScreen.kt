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
package de.entenmusic.settings

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.text.format.Formatter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.download.DownloadLimit
import de.entenmusic.download.DownloadSettings
import de.entenmusic.download.SongDownloads
import org.koin.compose.koinInject
import androidx.compose.ui.unit.dp
import de.entenmusic.R

/** Everything that belongs to the person and the app rather than to the music, in one place. */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenAlarm: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenImport: () -> Unit,
    onOpenCloudAi: () -> Unit,
    onOpenHomeOrder: () -> Unit,
    onOpenSmartHome: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenDebugLog: () -> Unit, // DEBUGLOG-TEMP
) {
    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                Text(
                    stringResource(R.string.settings_title),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Section(R.string.settings_section_profile)
            Entry(R.string.account_title, onOpenAccount)
            Entry(R.string.profiles_title, onOpenProfiles)
            Entry(R.string.home_order_entry, onOpenHomeOrder)

            Section(R.string.settings_section_playback)
            Entry(R.string.alarm_title, onOpenAlarm)

            Section(R.string.download_settings_title)
            DownloadSettingsBlock()

            Section(R.string.settings_section_data)
            Entry(R.string.backup_title, onOpenBackup)
            Entry(R.string.import_title, onOpenImport)

            Section(R.string.settings_section_connected)
            Entry(R.string.cloudai_title, onOpenCloudAi)
            Entry(R.string.smarthome_title, onOpenSmartHome)

            Section(R.string.settings_section_app)
            Entry(R.string.update_title, onOpenUpdate)
            Entry(R.string.debuglog_title, onOpenDebugLog) // DEBUGLOG-TEMP
        }
    }
}

@Composable
private fun Section(title: Int) {
    Text(
        stringResource(title),
        modifier = Modifier.padding(top = 12.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary,
    )
}

@Composable
private fun Entry(label: Int, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
}

/** Whether to download on mobile data, what the downloads take and deleting them. */
@Composable
private fun DownloadSettingsBlock() {
    val settings = koinInject<DownloadSettings>()
    val downloads = koinInject<SongDownloads>()
    val state by downloads.state.collectAsStateWithLifecycle()
    var wifiOnly by remember { mutableStateOf(settings.wifiOnly) }
    var maxBytes by remember { mutableStateOf(settings.maxBytes) }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Switch(checked = wifiOnly, onCheckedChange = {
            wifiOnly = it
            settings.wifiOnly = it
        })
        Text(stringResource(R.string.download_settings_wifi))
    }
    Text(
        stringResource(
            R.string.download_settings_used,
            Formatter.formatShortFileSize(LocalContext.current, state.usedBytes),
        ),
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(stringResource(R.string.download_settings_limit), style = MaterialTheme.typography.bodyMedium)
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        DownloadLimit.CHOICES.forEach { choice ->
            val gigabytes = DownloadLimit.gigabytes(choice)
            FilterChip(
                selected = maxBytes == choice,
                onClick = {
                    maxBytes = choice
                    settings.maxBytes = choice
                },
                label = {
                    Text(
                        if (gigabytes == null) stringResource(R.string.download_settings_limit_none)
                        else stringResource(R.string.download_settings_limit_gb, gigabytes.toInt()),
                    )
                },
            )
        }
    }
    OutlinedButton(
        enabled = state.usedBytes > 0 || state.busy,
        onClick = downloads::removeAll,
        modifier = Modifier.fillMaxWidth(),
    ) { Text(stringResource(R.string.download_settings_clear)) }
    Text(
        stringResource(R.string.download_settings_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
