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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import de.entenmusic.ui.SimpleTopBar
import me.knighthat.kreate3.preferences.Preferences
import me.knighthat.kreate3.provider.youtube.YouTubeAccountState
import me.knighthat.kreate3.provider.youtube.YouTubeChannel
import org.koin.androidx.compose.koinViewModel

/**
 * The YouTube account of the active profile: who is signed in, sign in and out, which channel it
 * acts as, and whether the app uses it. One profile has one YouTube session, several accounts come
 * with several profiles.
 */
@Composable
fun AccountScreen(
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: YouTubeAccountViewModel = koinViewModel(),
) {
    val account by viewModel.account.collectAsStateWithLifecycle()
    val channels by viewModel.channels.collectAsStateWithLifecycle()
    val pageId by viewModel.pageId.collectAsStateWithLifecycle()
    val enabled by Preferences.YOUTUBE_ACCOUNT_ENABLED.state.collectAsStateWithLifecycle()

    AccountContent(
        account = account,
        channels = channels,
        pageId = pageId,
        enabled = enabled,
        onBack = onBack,
        onSignIn = onSignIn,
        onSignOut = viewModel::signOut,
        onSwitchChannel = viewModel::switchTo,
        onEnabled = viewModel::setEnabled,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
internal fun AccountContent(
    account: YouTubeAccountState,
    channels: List<YouTubeChannel>,
    pageId: String,
    enabled: Boolean,
    onBack: () -> Unit,
    onSignIn: () -> Unit,
    onSignOut: () -> Unit,
    onSwitchChannel: (YouTubeChannel) -> Unit,
    onEnabled: (Boolean) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var picking by remember { mutableStateOf(false) }
    if (picking) {
        YouTubeChannelPicker(
            channels = channels,
            pageId = pageId,
            onPick = {
                picking = false
                onSwitchChannel(it)
            },
            onDismiss = { picking = false },
        )
    }

    Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column {
            SimpleTopBar(stringResource(R.string.account_title), onBack)
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .navigationBarsPadding(),
            ) {
                when (account) {
                    YouTubeAccountState.SignedOut, YouTubeAccountState.Ended -> {
                        Text(
                            stringResource(
                                if (account == YouTubeAccountState.Ended)
                                    R.string.account_ended
                                else
                                    R.string.account_signed_out
                            )
                        )
                        Button(onClick = onSignIn) { Text(stringResource(R.string.action_sign_in)) }
                    }

                    YouTubeAccountState.Checking ->
                        Text(stringResource(R.string.account_checking))

                    is YouTubeAccountState.Failed -> {
                        Text(
                            text = stringResource(
                                R.string.account_failed,
                                account.reason.orEmpty()
                            ),
                            color = MaterialTheme.colorScheme.error,
                        )
                        OutlinedButton(onClick = onRetry) {
                            Text(stringResource(R.string.action_retry))
                        }
                    }

                    is YouTubeAccountState.SignedIn -> {
                        Text(stringResource(R.string.account_signed_in, account.account.name))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(R.string.account_use))
                            Switch(checked = enabled, onCheckedChange = onEnabled)
                        }
                        if (channels.size > 1)
                            OutlinedButton(onClick = { picking = true }) {
                                Text(stringResource(R.string.action_switch_channel))
                            }
                        OutlinedButton(onClick = onSignOut) {
                            Text(stringResource(R.string.action_sign_out))
                        }
                        Text(
                            text = stringResource(R.string.account_sign_out_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
