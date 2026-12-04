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
package de.entenmusic.ente

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import de.entenmusic.R
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * The online model of the Ente (Google's Gemini API): off by default, with the user's own key and
 * the choice to use it only on Wi-Fi. See [GeminiCloudModel] for what leaves the phone.
 */
@Composable
fun CloudAiScreen(onBack: () -> Unit) {
    val settings = koinInject<CloudAiSettings>()
    val model = koinInject<GeminiCloudModel>()
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf(settings.enabled) }
    var key by remember { mutableStateOf(settings.apiKey) }
    var modelName by remember { mutableStateOf(settings.model) }
    var wifiOnly by remember { mutableStateOf(settings.wifiOnly) }
    var result by remember { mutableStateOf<String?>(null) }
    var testing by remember { mutableStateOf(false) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onBack) { Text(stringResource(R.string.action_back)) }
                Text(
                    stringResource(R.string.cloudai_title),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(stringResource(R.string.cloudai_explain), style = MaterialTheme.typography.bodyMedium)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    settings.enabled = it
                })
                Text(stringResource(R.string.cloudai_enabled))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Switch(checked = wifiOnly, onCheckedChange = {
                    wifiOnly = it
                    settings.wifiOnly = it
                })
                Text(stringResource(R.string.cloudai_wifi_only))
            }
            OutlinedTextField(
                value = key,
                onValueChange = {
                    key = it
                    settings.apiKey = it
                    result = null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                label = { Text(stringResource(R.string.cloudai_key)) },
            )
            OutlinedTextField(
                value = modelName,
                onValueChange = {
                    modelName = it
                    settings.model = it
                    result = null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.cloudai_model)) },
            )
            Button(
                enabled = !testing && key.isNotBlank(),
                onClick = {
                    testing = true
                    scope.launch {
                        result = model.test() ?: "OK"
                        testing = false
                    }
                },
            ) { Text(stringResource(R.string.cloudai_test)) }
            result?.let {
                Text(
                    if (it == "OK") stringResource(R.string.cloudai_test_ok)
                    else stringResource(R.string.cloudai_test_failed, it),
                    color = if (it == "OK") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}
