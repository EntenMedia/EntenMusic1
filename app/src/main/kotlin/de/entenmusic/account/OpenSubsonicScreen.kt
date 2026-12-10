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

package de.entenmusic.account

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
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
import de.entenmusic.ui.BackButton
import kotlinx.coroutines.launch
import me.knighthat.kreate3.constant.OpenSubsonicAuth
import me.knighthat.kreate3.preferences.Preferences
import me.knighthat.kreate3.preferences.Secrets
import me.knighthat.kreate3.provider.opensubsonic.OpenSubsonicProvider
import me.knighthat.kreate3.provider.opensubsonic.ServerCheck
import org.koin.compose.koinInject

/**
 * Sets up an OpenSubsonic server (Navidrome and the like): the switch, the address, the way to sign
 * in, and a test that says what the server answered. While the switch is off nothing is sent.
 */
@Composable
fun OpenSubsonicScreen(onBack: () -> Unit) {
    val provider = koinInject<OpenSubsonicProvider>()
    val scope = rememberCoroutineScope()
    val enabled by Preferences.OPEN_SUBSONIC_ENABLED.state.collectAsState()
    val auth by Preferences.OPEN_SUBSONIC_AUTH.state.collectAsState()
    val selfSigned by Preferences.OPEN_SUBSONIC_ALLOW_SELF_SIGNED.state.collectAsState()
    var url by remember { mutableStateOf(Preferences.OPEN_SUBSONIC_URL.value) }
    var username by remember { mutableStateOf(Secrets.OPEN_SUBSONIC_USERNAME.value) }
    var password by remember { mutableStateOf(Secrets.OPEN_SUBSONIC_PASSWORD.value) }
    var apiKey by remember { mutableStateOf(Secrets.OPEN_SUBSONIC_API_KEY.value) }
    var check by remember { mutableStateOf<ServerCheck?>(null) }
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
                BackButton(onBack)
                Text(
                    stringResource(R.string.subsonic_title),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(stringResource(R.string.subsonic_explain), style = MaterialTheme.typography.bodyMedium)

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Switch(checked = enabled, onCheckedChange = {
                    Preferences.OPEN_SUBSONIC_ENABLED.update(it)
                    check = null
                })
                Text(stringResource(R.string.subsonic_enabled))
            }

            OutlinedTextField(
                value = url,
                onValueChange = {
                    url = it
                    Preferences.OPEN_SUBSONIC_URL.update(it.trim())
                    check = null
                },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(stringResource(R.string.subsonic_url)) },
                supportingText = { Text(stringResource(R.string.subsonic_url_hint)) },
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = auth == OpenSubsonicAuth.PASSWORD,
                    onClick = { Preferences.OPEN_SUBSONIC_AUTH.update(OpenSubsonicAuth.PASSWORD); check = null },
                    label = { Text(stringResource(R.string.subsonic_auth_password)) },
                )
                FilterChip(
                    selected = auth == OpenSubsonicAuth.API_KEY,
                    onClick = { Preferences.OPEN_SUBSONIC_AUTH.update(OpenSubsonicAuth.API_KEY); check = null },
                    label = { Text(stringResource(R.string.subsonic_auth_key)) },
                )
            }

            if (auth == OpenSubsonicAuth.PASSWORD) {
                OutlinedTextField(
                    value = username,
                    onValueChange = {
                        username = it
                        Secrets.OPEN_SUBSONIC_USERNAME.update(it.trim())
                        check = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.subsonic_username)) },
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = {
                        password = it
                        Secrets.OPEN_SUBSONIC_PASSWORD.update(it)
                        check = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text(stringResource(R.string.subsonic_password)) },
                )
            } else {
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = {
                        apiKey = it
                        Secrets.OPEN_SUBSONIC_API_KEY.update(it.trim())
                        check = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    label = { Text(stringResource(R.string.subsonic_api_key)) },
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Switch(checked = selfSigned, onCheckedChange = {
                    Preferences.OPEN_SUBSONIC_ALLOW_SELF_SIGNED.update(it)
                    check = null
                })
                Text(stringResource(R.string.subsonic_self_signed))
            }

            Button(
                enabled = !testing,
                onClick = {
                    testing = true
                    scope.launch {
                        check = provider.checkCredentials()
                        testing = false
                    }
                },
            ) { Text(stringResource(R.string.subsonic_test)) }

            when (val result = check) {
                null -> Unit
                is ServerCheck.Success -> Text(
                    stringResource(
                        R.string.subsonic_ok,
                        result.server.type ?: stringResource(R.string.subsonic_unknown_server),
                        result.server.serverVersion ?: result.server.apiVersion,
                    ),
                    color = MaterialTheme.colorScheme.tertiary,
                )
                is ServerCheck.UntrustedCertificate -> {
                    val certificate = result.selfSigned
                    Text(stringResource(R.string.subsonic_cert_untrusted), color = MaterialTheme.colorScheme.error)
                    if (certificate != null) {
                        Text(
                            stringResource(R.string.subsonic_cert_fingerprint, certificate.host, certificate.fingerprint),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        OutlinedButton(onClick = {
                            provider.trust(certificate)
                            check = null
                        }) { Text(stringResource(R.string.subsonic_cert_trust)) }
                    }
                }
                is ServerCheck.CertificateChanged -> {
                    Text(stringResource(R.string.subsonic_cert_changed), color = MaterialTheme.colorScheme.error)
                    Text(
                        stringResource(R.string.subsonic_cert_fingerprint, result.host, result.fingerprint),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    OutlinedButton(onClick = {
                        provider.trust(result)
                        check = null
                    }) { Text(stringResource(R.string.subsonic_cert_trust)) }
                }
                else -> Text(
                    stringResource(
                        when (result) {
                            ServerCheck.Disabled -> R.string.subsonic_err_disabled
                            ServerCheck.NotConfigured -> R.string.subsonic_err_not_configured
                            ServerCheck.NotSubsonic -> R.string.subsonic_err_not_subsonic
                            is ServerCheck.Rejected -> R.string.subsonic_err_rejected
                            else -> R.string.subsonic_err_unreachable
                        },
                    ),
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (Preferences.OPEN_SUBSONIC_CERTIFICATE_HOST.value.isNotEmpty()) {
                OutlinedButton(onClick = {
                    provider.forgetCertificate()
                    check = null
                }) { Text(stringResource(R.string.subsonic_cert_forget)) }
            }
        }
    }
}
