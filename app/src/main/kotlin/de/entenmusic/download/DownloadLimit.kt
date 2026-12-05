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
package de.entenmusic.download

/** How much the downloads may take on the device. No Android types, so the rules are tested. */
object DownloadLimit {

    private const val GIGABYTE = 1024L * 1024L * 1024L

    /** The sizes the user can pick, in bytes, `0` is no limit. */
    val CHOICES: List<Long> = listOf(1 * GIGABYTE, 2 * GIGABYTE, 5 * GIGABYTE, 10 * GIGABYTE, 0L)

    /** 2 GB until the user picks another. */
    const val DEFAULT: Long = 2 * GIGABYTE

    /**
     * Whether no further song is started: the downloads have taken the [max] already. A song that
     * is loading when the limit is reached is finished, so the limit can be passed by one song.
     */
    fun reached(usedBytes: Long, max: Long): Boolean = max > 0 && usedBytes >= max

    /** "2 GB", or `null` for no limit. */
    fun gigabytes(max: Long): Long? = if (max <= 0) null else max / GIGABYTE
}
