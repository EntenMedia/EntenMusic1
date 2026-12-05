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
package de.entenmusic.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.entenmusic.R
import org.koin.compose.koinInject

/** The order of the blocks of the home screen, and which of them show. */
@Composable
fun HomeOrderScreen(onBack: () -> Unit) {
    val settings = koinInject<HomeLayoutSettings>()
    val layout by settings.layout.collectAsStateWithLifecycle()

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
                    stringResource(R.string.home_order_title),
                    modifier = Modifier.padding(start = 12.dp),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            Text(stringResource(R.string.home_order_hint), style = MaterialTheme.typography.bodyMedium)

            layout.order.forEachIndexed { index, section ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("${index + 1}.", modifier = Modifier.padding(end = 4.dp))
                    Text(stringResource(section.label()), modifier = Modifier.weight(1f))
                    TextButton(
                        enabled = index > 0,
                        onClick = { settings.update { it.moveUp(section) } },
                    ) { Text(stringResource(R.string.home_order_up)) }
                    TextButton(
                        enabled = index < layout.order.lastIndex,
                        onClick = { settings.update { it.moveDown(section) } },
                    ) { Text(stringResource(R.string.home_order_down)) }
                    Switch(
                        checked = section !in layout.hidden,
                        onCheckedChange = { shown -> settings.update { it.withHidden(section, !shown) } },
                    )
                }
                HorizontalDivider()
            }

            OutlinedButton(onClick = settings::reset, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.home_order_reset))
            }
        }
    }
}

/** What the user reads for the section. */
fun HomeSection.label(): Int = when (this) {
    HomeSection.ENTE -> R.string.home_ente
    HomeSection.GENRES -> R.string.home_genres
    HomeSection.SEASONAL -> R.string.home_seasonal
    HomeSection.FEATURED -> R.string.home_featured
    HomeSection.MINE -> R.string.home_my_playlists
}
