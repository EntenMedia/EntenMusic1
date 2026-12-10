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

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import de.entenmusic.playback.HOST_SUBSONIC
import de.entenmusic.playback.HOST_YOUTUBE
import de.entenmusic.playback.SCHEME
import java.io.File

/**
 * The place the downloaded songs are kept. It is in the app's own files (not the cache folder, the
 * system empties that when space runs short) and nothing deletes from it but the user. There must be
 * only one per folder, Koin hands out this one.
 */
@OptIn(UnstableApi::class)
class DownloadCache(context: Context) {
    val cache: Cache = SimpleCache(
        File(context.filesDir, "downloads"),
        NoOpCacheEvictor(),
        StandaloneDatabaseProvider(context),
    )
}

/** The key a song is kept under, the address the player opens it with. */
fun downloadKey(songId: String): String =
    de.entenmusic.playback.SongIds.serverIdOf(songId)?.let { "$SCHEME://$HOST_SUBSONIC/${encodeSegment(it)}" }
        ?: "$SCHEME://$HOST_YOUTUBE/$songId"

/** Percent-encodes what a path segment must not hold, the way the address of the song is written. */
private fun encodeSegment(text: String): String = buildString {
    for (byte in text.toByteArray(Charsets.UTF_8)) {
        val c = byte.toInt() and 0xff
        if (c.toChar() in 'A'..'Z' || c.toChar() in 'a'..'z' || c.toChar() in '0'..'9' || c.toChar() in "-._~") append(c.toChar())
        else append('%').append("%02X".format(c))
    }
}

/** The song a key belongs to, `null` for a key of anything else. */
fun songIdOfKey(key: String): String? =
    key.removePrefix(KEY_PREFIX).takeIf { key.startsWith(KEY_PREFIX) && it.isNotEmpty() }
        ?: key.removePrefix(SERVER_KEY_PREFIX).takeIf { key.startsWith(SERVER_KEY_PREFIX) && it.isNotEmpty() }
            ?.let(de.entenmusic.playback.SongIds::forServer)

private const val KEY_PREFIX = "$SCHEME://$HOST_YOUTUBE/"
private const val SERVER_KEY_PREFIX = "$SCHEME://$HOST_SUBSONIC/"

/** Whether the whole song under [key] is in the cache, a song that is half there does not count. */
@OptIn(UnstableApi::class)
internal fun Cache.holdsWhole(key: String): Boolean {
    val length = ContentMetadata.getContentLength(getContentMetadata(key))
    return length > 0 && isCached(key, 0, length)
}
