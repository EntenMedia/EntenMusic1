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
package de.entenmusic.importing

import de.entenmusic.ai.TrackMatcher
import de.entenmusic.ai.WantedTrack
import de.entenmusic.ai.toTrack
import de.entenmusic.library.SongStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.provider.youtube.YouTubeItem
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import me.knighthat.kreate3.provider.youtube.YouTubeSearchFilter

/** What looking up a list of songs came to. [missing] are the ones not found, nothing is guessed. */
data class ResolveResult(val songs: List<RemoteSong>, val missing: List<WantedTrack>)

/**
 * Finds songs by title and artist on YouTube Music, for the charts and the playlist import. A song
 * is only taken when [TrackMatcher] says it is the same one.
 */
class TrackResolver(
    private val provider: YouTubeProvider,
    private val store: SongStore,
) {

    /** The song for [wanted], stored, `null` when YouTube Music has none that matches. */
    suspend fun resolve(wanted: WantedTrack): RemoteSong? {
        val query = (listOf(wanted.title) + wanted.artists.take(1)).joinToString(" ")
        val found = provider.search(query, YouTubeSearchFilter.SONGS).items
            .filterIsInstance<YouTubeItem.SongItem>()
            .map { it.song }

        val byId = found.associateBy { it.song.id }
        val best = TrackMatcher.best(wanted, found.mapNotNull { it.toTrack() }) ?: return null
        val song = byId[best.id] ?: return null
        store.store(song)
        return song
    }

    /** The songs YouTube Music finds for the free text [query], for a search by hand. */
    suspend fun search(query: String): List<RemoteSong> =
        provider.search(query, YouTubeSearchFilter.SONGS).items
            .filterIsInstance<YouTubeItem.SongItem>()
            .map { it.song }

    /**
     * The search by hand: the text is searched in several spellings (as typed, without brackets and
     * "feat.", "Artist - Title" turned round, one word per ...) and the hits are put in order by how
     * many of the typed words they carry in title, artist or album. Songs that carry hardly any
     * of the words go to the end, the best match comes first.
     */
    suspend fun searchRanked(query: String): List<RemoteSong> {
        val found = LinkedHashMap<String, RemoteSong>()
        kotlinx.coroutines.coroutineScope {
            queryVariants(query).map { variant ->
                async {
                    try {
                        search(variant)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {
                        emptyList()
                    }
                }
            }.map { it.await() }
        }.flatten().forEach { found.putIfAbsent(it.song.id, it) }

        val words = words(query)
        val scored = found.values.map { it to score(words, it) }
        val good = scored.filter { it.second >= GOOD_SCORE }
        return (if (good.isNotEmpty()) good else scored)
            .sortedByDescending { it.second }
            .map { it.first }
            .take(MAX_MANUAL_RESULTS)
    }

    /** Stores a song the user picked by hand, so a playlist can hold it. */
    suspend fun adopt(song: RemoteSong) = store.store(song)

    /**
     * Looks the songs up one after the other. A failed lookup (no network, a refused request)
     * counts as not found for that song, the rest goes on, but a cancelled one stops it.
     *
     * @param onProgress called with how many are done and how many there are
     */
    suspend fun resolveAll(
        wanted: List<WantedTrack>,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): ResolveResult {
        val songs = mutableListOf<RemoteSong>()
        val missing = mutableListOf<WantedTrack>()
        wanted.forEachIndexed { index, track ->
            val song = try {
                resolve(track)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (song != null) songs += song else missing += track
            onProgress(index + 1, wanted.size)
        }
        return ResolveResult(songs, missing)
    }

    private companion object {
        const val GOOD_SCORE = 0.5
        const val MAX_MANUAL_RESULTS = 15
        val STOP_WORDS = setOf("feat", "ft", "featuring", "with", "mit", "and", "und", "the", "official", "video", "audio")

        fun fold(text: String): String =
            java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "").lowercase()

        fun words(text: String): List<String> =
            fold(text).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() && it !in STOP_WORDS }.distinct()

        /** The share of the typed words that are found in title, artists or album of [song]. */
        fun score(words: List<String>, song: RemoteSong): Double {
            if (words.isEmpty()) return 0.0
            val haystack = fold(
                listOfNotNull(song.song.name).plus(song.artists.mapNotNull { it.name })
                    .plus(listOfNotNull(song.album?.name)).joinToString(" ")
            )
            return words.count { it in haystack }.toDouble() / words.size
        }

        /** The spellings searched for: as typed, cleaned and, for "A - B", also "B A". */
        fun queryVariants(query: String): List<String> {
            val raw = query.trim().replace(Regex("\\s+"), " ")
            val cleaned = raw
                .replace(Regex("[\\(\\[][^\\)\\]]*[\\)\\]]"), " ")
                .replace(Regex("(?i)\\b(feat|ft|featuring)\\.?\\b.*$"), " ")
                .replace(Regex("[-–—&,;:/|\"“”„]+"), " ")
                .replace(Regex("\\s+"), " ").trim()
            val parts = raw.split(Regex("\\s[-–—]\\s"), limit = 2)
            val turned = if (parts.size == 2) listOf("${parts[1].trim()} ${parts[0].trim()}") else emptyList()
            return (listOf(raw, cleaned) + turned).filter { it.isNotBlank() }.distinct()
        }
    }
}
