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

package de.entenmusic.lyrics

import me.knighthat.kreate3.lyrics.FoundLyrics
import me.knighthat.kreate3.lyrics.LyricsContent
import me.knighthat.kreate3.lyrics.LyricsFinder
import me.knighthat.kreate3.lyrics.LyricsQuery
import me.knighthat.kreate3.lyrics.parseLyrics
import me.knighthat.kreate3.model.LyricsProvider
import me.knighthat.kreate3.model.LyricsSync
import me.knighthat.kreate3.model.Origin
import kotlin.time.Duration.Companion.milliseconds

/** Lyrics ready to show, with who they are from. */
data class ShownLyrics(val content: LyricsContent, val credit: String?, val provider: LyricsProvider)

/**
 * Finds the lyrics of a song: the copy on the device first (unless [LyricsSettings.alwaysLive]),
 * then the sources the person chose, in their order, see [LyricsFinder].
 *
 * @throws me.knighthat.kreate3.lyrics.LyricsException when nothing was found and a source failed
 */
class LyricsRepository(
    private val finder: LyricsFinder,
    private val store: LyricsStore,
    private val settings: LyricsSettings,
) {

    suspend fun find(songId: String, origin: Origin, title: String, artists: List<String>, durationMs: Long): ShownLyrics? {
        if (!settings.alwaysLive) {
            store.read(songId)?.let { return it.shown() }
        }
        val chosen = settings.sources.mapNotNull { finder.source(it) }
        if (chosen.isEmpty()) return null
        val query = LyricsQuery(
            songId = songId,
            origin = origin,
            title = title,
            artists = artists,
            duration = durationMs.takeIf { it > 0 }?.milliseconds,
        )
        return LyricsFinder(chosen).find(query)?.shown()
    }

    /** Finds lyrics for a song and keeps them on the device, for a download. `false` when there were none. */
    suspend fun keep(songId: String, origin: Origin, title: String, artists: List<String>, durationMs: Long): Boolean {
        val found = LyricsFinder(settings.sources.mapNotNull { finder.source(it) }).find(
            LyricsQuery(songId, origin, title, artists, null, durationMs.takeIf { it > 0 }?.milliseconds),
            wanted = LyricsSync.LINE,
        ) ?: return false
        return store.write(songId, found)
    }

    /** Keeps text the person gave, plain, LRC or TTML. */
    suspend fun import(songId: String, text: String): ShownLyrics? {
        val content = parseLyrics(text)
        val found = FoundLyrics(text.trim(), content.sync, LyricsProvider.FILE, null)
        if (!store.write(songId, found)) return null
        return ShownLyrics(content, null, LyricsProvider.FILE)
    }

    suspend fun remove(songId: String) = store.delete(songId)

    private suspend fun FoundLyrics.shown() = ShownLyrics(
        parseLyrics(text),
        credit ?: finder.source(source)?.name?.let { "Quelle: $it" },
        source,
    )
}
