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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.entenmusic.R
import de.entenmusic.ai.AutoPeriod
import de.entenmusic.ente.PeriodCover
import de.entenmusic.library.PlaylistCoverImage
import me.knighthat.kreate3.database.model.UserPlaylist
import java.time.LocalDate
import java.time.Month
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import java.time.format.TextStyle
import java.util.Locale

/**
 * A best-of playlist the app made for a week, a month or a year, read from its name
 * ("Ente: Woche 49 · 2026", "Ente: Dezember · 2026, Alternative").
 *
 * @property label what the card says: "Woche 49 · 2026", "Dezember · 2026", "Jahr 2026"
 * @property end the last day of the period, newer lists have a later one
 */
data class KeptList(
    val playlist: UserPlaylist,
    val period: AutoPeriod,
    val alternative: Boolean,
    val label: String,
    val end: LocalDate,
)

/** The best-of playlists among [playlists], the newest period first. */
fun keptListsOf(playlists: List<UserPlaylist>): List<KeptList> =
    playlists.mapNotNull { list ->
        val (period, alternative) = PeriodCover.periodOf(list.name) ?: return@mapNotNull null
        val parts = list.name.removePrefix("Ente: ").removeSuffix(", Alternative").split(" · ")
        val year = parts.getOrNull(1)?.trim()?.toIntOrNull()
        val end = year?.let { endOf(period, parts[0].trim(), it) }
        val label = when {
            period == AutoPeriod.YEAR && year != null -> "Jahr $year"
            else -> parts.joinToString(" · ")
        }
        KeptList(list, period, alternative, label, end ?: LocalDate.MIN)
    }.sortedWith(
        // A year ends with its last month, the larger period first when the end is the same
        compareByDescending<KeptList> { it.end }.thenByDescending { it.period.ordinal }.thenByDescending { it.playlist.id },
    )

private fun endOf(period: AutoPeriod, first: String, year: Int): LocalDate? = try {
    when (period) {
        AutoPeriod.YEAR -> LocalDate.of(year, 12, 31)
        AutoPeriod.MONTH -> {
            val month = Month.entries.firstOrNull { it.getDisplayName(TextStyle.FULL, Locale.GERMAN) == first }
            month?.let { LocalDate.of(year, it, 1).with(TemporalAdjusters.lastDayOfMonth()) }
        }
        AutoPeriod.WEEK -> {
            val week = first.removePrefix("Woche").trim().toIntOrNull()
            week?.let {
                LocalDate.of(year, 1, 4)
                    .with(IsoFields.WEEK_OF_WEEK_BASED_YEAR, it.toLong())
                    .with(java.time.DayOfWeek.SUNDAY)
            }
        }
    }
} catch (_: java.time.DateTimeException) {
    null
}

/**
 * The home screen's best-of area: the four newest of the user's own review and the four newest
 * alternative playlists, labelled with their week, month or year. "Mehr" opens all of them.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeptBestOf(
    kept: List<KeptList>,
    covers: Map<Long, List<android.net.Uri>>,
    onOpen: (Long) -> Unit,
) {
    val own = remember(kept) { kept.filterNot { it.alternative } }
    val alternatives = remember(kept) { kept.filter { it.alternative } }
    var all by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.home_kept_best_of),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary,
            )
            if (own.size > SHOWN || alternatives.size > SHOWN) {
                TextButton(onClick = { all = true }) { Text(stringResource(R.string.home_kept_more)) }
            }
        }
        KeptRow(stringResource(R.string.home_kept_own), own.take(SHOWN), covers, onOpen)
        KeptRow(stringResource(R.string.home_kept_alternatives), alternatives.take(SHOWN), covers, onOpen)
    }

    if (all) {
        ModalBottomSheet(onDismissRequest = { all = false }) {
            LazyColumn(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                item {
                    Text(
                        stringResource(R.string.home_kept_older_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                listOf(
                    AutoPeriod.WEEK to R.string.home_kept_weeks,
                    AutoPeriod.MONTH to R.string.home_kept_months,
                    AutoPeriod.YEAR to R.string.home_kept_years,
                ).forEach { (period, title) ->
                    val lists = kept.filter { it.period == period }
                    if (lists.isEmpty()) return@forEach
                    item(key = "title:$period") {
                        Text(
                            stringResource(title),
                            modifier = Modifier.padding(top = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    items(lists, key = { it.playlist.id }) { list ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    all = false
                                    onOpen(list.playlist.id)
                                },
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            PlaylistCoverImage(list.playlist.thumbnail, covers[list.playlist.id].orEmpty(), 48.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(list.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    stringResource(if (list.alternative) R.string.home_kept_alternative else R.string.home_kept_real),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
                item { Text("", modifier = Modifier.padding(bottom = 24.dp)) }
            }
        }
    }
}

@Composable
private fun KeptRow(
    title: String,
    lists: List<KeptList>,
    covers: Map<Long, List<android.net.Uri>>,
    onOpen: (Long) -> Unit,
) {
    if (lists.isEmpty()) return
    Text(title, style = MaterialTheme.typography.labelLarge)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(lists, key = { it.playlist.id }) { list ->
            Column(
                modifier = Modifier
                    .width(96.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpen(list.playlist.id) },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                PlaylistCoverImage(list.playlist.thumbnail, covers[list.playlist.id].orEmpty(), 96.dp)
                Text(
                    list.label,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private const val SHOWN = 4
