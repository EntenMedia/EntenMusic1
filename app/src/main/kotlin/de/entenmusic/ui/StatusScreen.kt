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
package de.entenmusic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import me.knighthat.kreate3.database.model.Song
import me.knighthat.kreate3.provider.youtube.YouTubeAccountState
import me.knighthat.kreate3.provider.youtube.YouTubeAccountStore
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import org.koin.compose.koinInject

private sealed interface SearchState {
    data object Idle : SearchState
    data object Loading : SearchState
    data class Done(val songs: List<Song>) : SearchState
    data class Failed(val reason: String?) : SearchState
}

/**
 * The first screen: shows that the taken over YouTube module is wired up. It reads the real
 * account state and runs a real search, nothing here is made up. It is replaced by the home
 * screen in step 6.
 */
@Composable
fun StatusScreen(onOpenAccount: () -> Unit) {
    val accounts = koinInject<YouTubeAccountStore>()
    val provider = koinInject<YouTubeProvider>()
    val account by accounts.state.collectAsStateWithLifecycle()

    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var search by remember { mutableStateOf<SearchState>(SearchState.Idle) }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            Text(
                text = accountText(account),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenAccount) {
                Text(stringResource(R.string.account_title))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    label = { Text(stringResource(R.string.search_label)) },
                )
                Button(
                    enabled = query.isNotBlank() && search !is SearchState.Loading,
                    onClick = {
                        val text = query.trim()
                        scope.launch {
                            search = SearchState.Loading
                            search = try {
                                SearchState.Done(provider.search(text, limit = 25).songs)
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                SearchState.Failed(e.message)
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.search_button))
                }
            }

            when (val state = search) {
                SearchState.Idle -> Unit
                SearchState.Loading -> Text(stringResource(R.string.search_loading))
                is SearchState.Failed -> Text(
                    text = stringResource(R.string.search_failed, state.reason.orEmpty()),
                    color = MaterialTheme.colorScheme.error,
                )

                is SearchState.Done ->
                    if (state.songs.isEmpty())
                        Text(stringResource(R.string.search_empty))
                    else
                        LazyColumn(modifier = Modifier.fillMaxWidth()) {
                            items(state.songs, key = { it.id }) { song ->
                                Text(
                                    text = song.name ?: song.id,
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                HorizontalDivider()
                            }
                        }
            }
        }
    }
}

@Composable
private fun accountText(state: YouTubeAccountState): String =
    when (state) {
        YouTubeAccountState.SignedOut -> stringResource(R.string.account_signed_out)
        YouTubeAccountState.Checking -> stringResource(R.string.account_checking)
        is YouTubeAccountState.SignedIn ->
            stringResource(R.string.account_signed_in, state.account.name)

        YouTubeAccountState.Ended -> stringResource(R.string.account_ended)
        is YouTubeAccountState.Failed ->
            stringResource(R.string.account_failed, state.reason.orEmpty())
    }
