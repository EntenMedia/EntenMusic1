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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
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
    onOpenSmartHome: () -> Unit,
    onOpenUpdate: () -> Unit,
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

            Section(R.string.settings_section_playback)
            Entry(R.string.alarm_title, onOpenAlarm)

            Section(R.string.settings_section_data)
            Entry(R.string.backup_title, onOpenBackup)
            Entry(R.string.import_title, onOpenImport)

            Section(R.string.settings_section_connected)
            Entry(R.string.cloudai_title, onOpenCloudAi)
            Entry(R.string.smarthome_title, onOpenSmartHome)

            Section(R.string.settings_section_app)
            Entry(R.string.update_title, onOpenUpdate)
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
