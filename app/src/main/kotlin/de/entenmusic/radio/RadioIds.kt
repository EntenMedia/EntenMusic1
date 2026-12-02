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
package de.entenmusic.radio

/**
 * The ids of radio stations in the player. A song's id is YouTube's, a station's starts with
 * [PREFIX], so the history and the statistics can tell them apart: radio titles never count as
 * music that was played.
 */
object RadioIds {

    const val PREFIX = "radio:"

    fun of(stationId: String) = PREFIX + stationId

    fun isRadio(mediaId: String?) = mediaId?.startsWith(PREFIX) == true
}
