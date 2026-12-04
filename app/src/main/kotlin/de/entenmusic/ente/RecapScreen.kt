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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.entenmusic.R
import de.entenmusic.ai.AutoPeriod
import de.entenmusic.ai.ListeningRecap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The pages of a recap, in the order they are shown. */
internal enum class RecapSlide { INTRO, TIME, TOP_SONG, TOP_SONGS, TOP_ARTISTS, NEW_ARTISTS, DAYS, OUTRO }

/** The pages there is something to say on: a recap without listens has none, one without new artists skips that page. */
internal fun slidesOf(recap: ListeningRecap): List<RecapSlide> {
    if (recap.isEmpty) return emptyList()
    return RecapSlide.entries.filter { slide ->
        when (slide) {
            RecapSlide.TOP_SONG -> recap.topSong != null
            RecapSlide.TOP_SONGS -> recap.topSongs.size > 1
            RecapSlide.TOP_ARTISTS -> recap.topArtists.isNotEmpty()
            RecapSlide.NEW_ARTISTS -> recap.newArtistCount > 0
            RecapSlide.DAYS -> recap.busiestDay != null
            else -> true
        }
    }
}

/**
 * A small slideshow of what the user listened to in the week, the month or the year, like the
 * year in review of a streaming service: it goes on by itself every few seconds (the user can pause
 * it or turn the pages), and counts only the user's own listening.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RecapScreen(recap: ListeningRecap, onClose: () -> Unit) {
    val slides = remember(recap) { slidesOf(recap) }
    val scope = rememberCoroutineScope()

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .safeDrawingPadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (slides.isEmpty()) {
                Text(
                    stringResource(R.string.recap_empty),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                )
                Button(onClick = onClose) { Text(stringResource(R.string.recap_close)) }
                return@Column
            }

            val pager = rememberPagerState(pageCount = { slides.size })
            var running by remember { mutableStateOf(true) }
            // Every page stays a few seconds, then the next one comes. The last one stays
            LaunchedEffect(pager.currentPage, running) {
                if (running && pager.currentPage < slides.lastIndex) {
                    delay(PAGE_MS)
                    pager.animateScrollToPage(pager.currentPage + 1)
                }
            }

            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { page ->
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Page(slides[page], recap)
                }
            }
            Text(
                "${pager.currentPage + 1} / ${slides.size}",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                OutlinedButton(
                    enabled = pager.currentPage > 0,
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } },
                ) { Text(stringResource(R.string.recap_back)) }
                OutlinedButton(onClick = { running = !running }) {
                    Text(stringResource(if (running) R.string.recap_pause else R.string.recap_resume))
                }
                OutlinedButton(
                    enabled = pager.currentPage < slides.lastIndex,
                    onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                ) { Text(stringResource(R.string.recap_next)) }
                TextButton(onClick = onClose) { Text(stringResource(R.string.recap_close)) }
            }
        }
    }
}

@Composable
private fun Page(slide: RecapSlide, recap: ListeningRecap) {
    Column(
        modifier = Modifier.padding(horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        when (slide) {
            RecapSlide.INTRO -> {
                Big(
                    stringResource(
                        when (recap.period) {
                            AutoPeriod.WEEK -> R.string.recap_intro_week
                            AutoPeriod.MONTH -> R.string.recap_intro_month
                            AutoPeriod.YEAR -> R.string.recap_intro_year
                        }
                    )
                )
                Small(stringResource(R.string.recap_intro_note))
            }

            RecapSlide.TIME -> {
                Big(pluralStringResource(R.plurals.recap_minutes, recap.minutes, recap.minutes))
                Small(pluralStringResource(R.plurals.recap_plays, recap.plays, recap.plays))
                Small(stringResource(R.string.recap_songs_artists, recap.songs, recap.artists))
                if (recap.previousMinutes > 0) {
                    val change = (recap.minutes - recap.previousMinutes) * 100 / recap.previousMinutes
                    Small(
                        if (change >= 0) stringResource(R.string.recap_more, change, recap.previousMinutes)
                        else stringResource(R.string.recap_less, -change, recap.previousMinutes)
                    )
                }
            }

            RecapSlide.TOP_SONG -> recap.topSong?.let {
                Small(stringResource(R.string.recap_top_song))
                Big(it.name)
                Small(pluralStringResource(R.plurals.recap_times, it.plays, it.plays))
            }

            RecapSlide.TOP_SONGS -> {
                Small(stringResource(R.string.recap_top_songs))
                recap.topSongs.forEachIndexed { index, song ->
                    Line("${index + 1}. ${song.name} (${song.plays}×)")
                }
            }

            RecapSlide.TOP_ARTISTS -> {
                Small(stringResource(R.string.recap_top_artists))
                recap.topArtists.forEachIndexed { index, artist ->
                    Line("${index + 1}. ${artist.name} (${artist.plays}×)")
                }
            }

            RecapSlide.NEW_ARTISTS -> {
                Big(pluralStringResource(R.plurals.recap_new_artists, recap.newArtistCount, recap.newArtistCount))
                recap.newArtists.forEach { Line(it) }
                if (recap.newArtistCount > recap.newArtists.size) {
                    Small(stringResource(R.string.recap_and_more, recap.newArtistCount - recap.newArtists.size))
                }
                Small(stringResource(R.string.recap_new_note))
            }

            RecapSlide.DAYS -> {
                Big(pluralStringResource(R.plurals.recap_days, recap.activeDays, recap.activeDays))
                recap.busiestDay?.let {
                    Small(
                        stringResource(
                            R.string.recap_busiest,
                            it.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
                            it.minutes,
                        )
                    )
                }
            }

            RecapSlide.OUTRO -> {
                Big(stringResource(R.string.recap_outro))
                Small(stringResource(R.string.recap_outro_note))
            }
        }
    }
}

@Composable
private fun Big(text: String) =
    Text(text, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.secondary, textAlign = TextAlign.Center)

@Composable
private fun Small(text: String) =
    Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)

@Composable
private fun Line(text: String) =
    Text(text, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)

private const val PAGE_MS = 5_000L
