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
package de.entenmusic.ai

/**
 * A song as the AI sees it: only what the rules need. The app maps its own types to this, see
 * `AiMappers`. Ids are the ones of the source, the same song can have several of them (single,
 * album, video upload), [key] tells those apart from different songs.
 */
data class Track(
    val id: String,
    val title: String,
    val artists: List<String>,
    val durationSeconds: Int? = null,
) {

    /** Normalised artist names, without empty ones. */
    val artistKeys: List<String>
        get() = artists.map(::normalizeText).filter { it.isNotEmpty() }

    /** Same for the same title by the same first artist, whatever the id. */
    val key: String
        get() = normalizeText(title) + "|" + (artistKeys.firstOrNull() ?: "")
}

/**
 * One listen.
 *
 * @property atMillis when it started, epoch milliseconds
 * @property playedSeconds how long it was played, a skipped song has few
 */
data class Listen(val track: Track, val atMillis: Long, val playedSeconds: Int)

// Tags that don't make another song, like "(feat. X)" or "[Official Video]". "(Live)" or
// "(Remix)" stay: those are other versions
private val NOISE = Regex(
    """[(\[]\s*(?:feat|ft|official|video|audio|lyric|lyrics|remaster|remastered|hd|hq)\b[^)\]]*[)\]]""",
    RegexOption.IGNORE_CASE,
)
private val NOT_LETTER_OR_DIGIT = Regex("""[^\p{L}\p{N}]+""")

/** Lower case, without noise tags, punctuation and doubled spaces. */
fun normalizeText(text: String): String =
    NOT_LETTER_OR_DIGIT.replace(NOISE.replace(text, " "), " ").trim().lowercase()
