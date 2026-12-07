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
package de.entenmusic.playback

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlin.random.Random

/** How the player looks as a whole: four layouts that differ in shape, not only in colour. */
enum class PlayerLayout { CLASSIC, VINYL, POSTER, COMPACT }

/** How the progress of the song is drawn. */
enum class ProgressStyle { LINE, BARS, WAVE, SEGMENTS }

/** The small buttons under the main row that can be shown or left out. */
enum class PlayerControl { SHUFFLE, REPEAT, FAVORITE, PLAYLIST_ADD, DOWNLOAD, LYRICS, SLEEP, MORE, SIMILAR }

/** What the user chose for the player. The play, back and next buttons are always there. */
data class PlayerStyle(
    val layout: PlayerLayout = PlayerLayout.CLASSIC,
    val progress: ProgressStyle = ProgressStyle.LINE,
    val controls: Set<PlayerControl> = PlayerControl.entries.toSet(),
    val skipButtons: Boolean = true,
    val upNext: Boolean = true,
    val blurredBackground: Boolean = true,
) {
    /** For the preferences, e.g. `layout=VINYL;progress=BARS;controls=SHUFFLE,REPEAT;skip=1;next=1;blur=1`. */
    fun encode(): String = listOf(
        "layout=${layout.name}",
        "progress=${progress.name}",
        "controls=${controls.joinToString(",") { it.name }}",
        "skip=${if (skipButtons) 1 else 0}",
        "next=${if (upNext) 1 else 0}",
        "blur=${if (blurredBackground) 1 else 0}",
    ).joinToString(";")

    companion object {
        /** What [encode] wrote; anything unreadable or unknown gives the default for that part. */
        fun decode(text: String?): PlayerStyle {
            if (text.isNullOrBlank()) return PlayerStyle()
            val parts = text.split(";").mapNotNull { part ->
                part.split("=", limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
            }.toMap()
            val default = PlayerStyle()
            return PlayerStyle(
                layout = PlayerLayout.entries.firstOrNull { it.name == parts["layout"] } ?: default.layout,
                progress = ProgressStyle.entries.firstOrNull { it.name == parts["progress"] } ?: default.progress,
                controls = parts["controls"]?.let { saved ->
                    saved.split(",").mapNotNull { name -> PlayerControl.entries.firstOrNull { it.name == name } }.toSet()
                } ?: default.controls,
                skipButtons = parts["skip"]?.let { it == "1" } ?: default.skipButtons,
                upNext = parts["next"]?.let { it == "1" } ?: default.upNext,
                blurredBackground = parts["blur"]?.let { it == "1" } ?: default.blurredBackground,
            )
        }

        /**
         * The heights (0.2 to 1) of the [count] bars of the bar display; a song always gets the
         * same ones, so they look like its own signature, not like a real analysis of the sound.
         */
        fun barHeights(seed: String, count: Int): List<Float> {
            val random = Random(seed.hashCode())
            return List(count) { 0.2f + random.nextFloat() * 0.8f }
        }
    }
}

/** The player's look, kept in a small file of its own and offered as a flow. */
class PlayerStyleSettings(context: Context) {
    private val store = context.applicationContext.getSharedPreferences("player_style", Context.MODE_PRIVATE)
    private val _style = MutableStateFlow(PlayerStyle.decode(store.getString("style", null)))
    val style: StateFlow<PlayerStyle> = _style

    fun update(change: (PlayerStyle) -> PlayerStyle) {
        val next = change(_style.value)
        _style.value = next
        store.edit { putString("style", next.encode()) }
    }
}
