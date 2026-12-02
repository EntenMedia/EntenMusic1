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
 * How close recommendations stay to what the user knows. Saved per account, [DEFAULT] until the
 * user picks one.
 *
 * @property noveltyShare share of the results that should come from artists the user never
 * listened to
 * @property maxPerArtist most results of one artist, so one doesn't fill the list
 * @property sameArtistOnly only artists the recommendation starts from
 * @property allowHeard whether songs the user already listened to may come back
 */
enum class SimilarityLevel(
    val noveltyShare: Double,
    val maxPerArtist: Int,
    val sameArtistOnly: Boolean,
    val allowHeard: Boolean,
) {
    VERY_SIMILAR(0.0, 3, false, true),
    SAME_ARTIST(0.0, Int.MAX_VALUE, true, true),
    BALANCED(0.3, 2, false, true),
    DISCOVER(0.7, 2, false, false);

    companion object {
        val DEFAULT = BALANCED
    }
}
