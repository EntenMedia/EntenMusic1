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

import me.knighthat.kreate3.database.repository.RemoteSong
import me.knighthat.kreate3.model.Origin

/**
 * Where a song comes from, told by its id. YouTube ids stay as they are (the library already holds
 * them), the songs of an OpenSubsonic server start with [SERVER_PREFIX] and the files other apps
 * opened with [FILE_PREFIX], so ids of different sources can never be mixed up.
 */
object SongIds {
    const val SERVER_PREFIX = "sub:"
    const val FILE_PREFIX = "file:"

    fun originOf(id: String): Origin = when {
        id.startsWith(SERVER_PREFIX) -> Origin.OPEN_SUBSONIC
        id.startsWith(FILE_PREFIX) -> Origin.LOCAL
        else -> Origin.YOUTUBE
    }

    fun isYouTube(id: String): Boolean = originOf(id) == Origin.YOUTUBE

    fun forServer(serverId: String): String = SERVER_PREFIX + serverId

    /** The id the server knows the song by, `null` for a song of another source. */
    fun serverIdOf(id: String): String? = id.removePrefix(SERVER_PREFIX).takeIf { id.startsWith(SERVER_PREFIX) && it.isNotEmpty() }
}

/**
 * The songs of other sources than YouTube seen lately (a server's search hits), so a menu can
 * store one without asking YouTube about it. Only in memory, the library holds what was stored.
 */
object KnownSongs {
    private const val LIMIT = 300
    private val songs = object : LinkedHashMap<String, RemoteSong>(LIMIT, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, RemoteSong>?) = size > LIMIT
    }

    @Synchronized
    fun put(song: RemoteSong) {
        songs[song.song.id] = song
    }

    @Synchronized
    fun get(id: String): RemoteSong? = songs[id]
}
