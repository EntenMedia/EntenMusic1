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
import androidx.annotation.OptIn
import androidx.core.content.edit
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheEvictor
import androidx.media3.datasource.cache.CacheSpan
import androidx.media3.datasource.cache.SimpleCache
import java.io.File
import java.util.TreeSet

/** What the user decided about the cache of the songs heard and the one of the pictures. */
class CacheSettings(context: Context) {

    private val store = context.applicationContext.getSharedPreferences("cache", Context.MODE_PRIVATE)

    /** How much the songs heard may take in bytes, `0` keeps none. [DEFAULT_SONG_BYTES] by default. */
    var songBytes: Long
        get() = store.getLong("song_bytes", DEFAULT_SONG_BYTES)
        set(value) = store.edit { putLong("song_bytes", value) }

    /** How much the cover pictures may take on disk, read when the app starts. */
    var imageBytes: Long
        get() = store.getLong("image_bytes", DEFAULT_IMAGE_BYTES)
        set(value) = store.edit { putLong("image_bytes", value) }

    companion object {
        private const val MEGABYTE = 1024L * 1024L
        const val DEFAULT_SONG_BYTES = 512 * MEGABYTE
        const val DEFAULT_IMAGE_BYTES = 96 * MEGABYTE

        /** The sizes offered for the songs heard, `0` is off. */
        val SONG_CHOICES = listOf(0L, 256 * MEGABYTE, 512 * MEGABYTE, 1024 * MEGABYTE, 2048 * MEGABYTE, 5120 * MEGABYTE)

        /** The sizes offered for the pictures. */
        val IMAGE_CHOICES = listOf(48 * MEGABYTE, 96 * MEGABYTE, 250 * MEGABYTE, 500 * MEGABYTE)
    }
}

/**
 * The songs heard, kept so that hearing one again needs no network. It is in the cache folder of
 * the app, the oldest songs go first when it is full ([CacheSettings.songBytes]). Every song is
 * kept per quality, see [qualityKey]. There must be only one per folder, Koin hands out this one.
 */
@OptIn(UnstableApi::class)
class SongCache(context: Context, private val settings: CacheSettings) {

    val cache: Cache = SimpleCache(
        File(context.cacheDir, "song_cache"),
        LimitedEvictor { settings.songBytes },
        StandaloneDatabaseProvider(context),
    )

    val enabled: Boolean get() = settings.songBytes > 0

    val usedBytes: Long get() = cache.cacheSpace

    /** Deletes everything that was kept. */
    fun clear() {
        for (key in HashSet(cache.keys)) cache.removeResource(key)
    }
}

/** The key a song is kept under: its address and the quality it was heard in, so qualities never mix. */
internal fun qualityKey(address: String, quality: String): String = "$address#$quality"

/** Evicts the span heard longest ago when the cache is above the limit, which may change while it runs. */
@OptIn(UnstableApi::class)
internal class LimitedEvictor(private val limit: () -> Long) : CacheEvictor {

    private val leastRecentlyUsed = TreeSet<CacheSpan> { a, b ->
        val byTime = a.lastTouchTimestamp.compareTo(b.lastTouchTimestamp)
        if (byTime == 0) a.compareTo(b) else byTime
    }
    private var currentSize = 0L

    override fun requiresCacheSpanTouches() = true

    override fun onCacheInitialized() {}

    override fun onStartFile(cache: Cache, key: String, position: Long, length: Long) {
        if (length != C.LENGTH_UNSET.toLong()) evict(cache, length)
    }

    override fun onSpanAdded(cache: Cache, span: CacheSpan) {
        leastRecentlyUsed.add(span)
        currentSize += span.length
        evict(cache, 0)
    }

    override fun onSpanRemoved(cache: Cache, span: CacheSpan) {
        leastRecentlyUsed.remove(span)
        currentSize -= span.length
    }

    override fun onSpanTouched(cache: Cache, oldSpan: CacheSpan, newSpan: CacheSpan) {
        onSpanRemoved(cache, oldSpan)
        onSpanAdded(cache, newSpan)
    }

    private fun evict(cache: Cache, requiredSpace: Long) {
        while (currentSize + requiredSpace > limit() && leastRecentlyUsed.isNotEmpty()) {
            cache.removeSpan(leastRecentlyUsed.first())
        }
    }
}

/**
 * Opens a song of the app with [cached] (the one that keeps what it reads) while [useCache] says
 * so, everything else (radio stations, files of other apps) with [plain]. Which one is chosen when
 * the source is opened, so a change of the setting counts from the next song.
 */
@OptIn(UnstableApi::class)
internal class ChoosingDataSource(
    private val cached: DataSource,
    private val plain: DataSource,
    private val useCache: () -> Boolean,
) : DataSource {

    private var current: DataSource = plain

    override fun addTransferListener(listener: TransferListener) {
        cached.addTransferListener(listener)
        plain.addTransferListener(listener)
    }

    override fun open(dataSpec: DataSpec): Long {
        current = if (useCache() && dataSpec.uri.scheme == SCHEME) cached else plain
        return current.open(dataSpec)
    }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int = current.read(buffer, offset, length)

    override fun getUri() = current.uri

    override fun getResponseHeaders() = current.responseHeaders

    override fun close() = current.close()
}
