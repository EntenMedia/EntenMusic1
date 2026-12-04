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

import androidx.annotation.OptIn
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MimeTypes
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import kotlinx.coroutines.runBlocking
import me.knighthat.kreate3.provider.youtube.YouTubeProvider
import okhttp3.Call
import okhttp3.Request

/**
 * The network side of the player and of the downloads: every request goes through the client the
 * provider says (YouTube refuses an address read from another network than the one that asked for
 * it), and an `entenmusic://youtube/<id>` address is turned into the stream [picker] chooses.
 */
@OptIn(UnstableApi::class)
internal fun streamDataSources(youTube: YouTubeProvider, picker: StreamPicker): DataSource.Factory {
    val callFactory = object : Call.Factory {
        override fun newCall(request: Request): Call =
            runBlocking { youTube.streamClient() }.newCall(request)
    }
    return ResolvingDataSource.Factory(
        OkHttpDataSource.Factory(callFactory),
        ResolvingDataSource.Resolver { spec -> resolveSpec(picker, spec) },
    )
}

/** Turns the address of a queued song into its stream, any other address stays as it is. */
@OptIn(UnstableApi::class)
internal fun resolveSpec(picker: StreamPicker, spec: DataSpec): DataSpec {
    if (spec.uri.scheme != SCHEME) return spec

    val songId = spec.uri.lastPathSegment ?: throw SongUnavailableException(spec.uri.toString())
    val stream = picker.pick(songId)
    return spec.buildUpon()
        .setUri(stream.url.toUri())
        .setHttpRequestHeaders(spec.httpRequestHeaders + stream.headers)
        .build()
}

/**
 * [upstream] with the downloads in front: what a song's download holds is read from the device, so
 * it plays without a network and without asking YouTube for a stream. This one never writes to the
 * cache, only the downloads do (see [SongDownloads]), so listening fills nothing up.
 */
@OptIn(UnstableApi::class)
internal fun playbackDataSources(cache: Cache, upstream: DataSource.Factory): DataSource.Factory =
    CacheDataSource.Factory()
        .setCache(cache)
        .setCacheWriteDataSinkFactory(null)
        .setUpstreamDataSourceFactory(upstream)

/** [upstream] that keeps what it reads in the cache, for the downloads. */
@OptIn(UnstableApi::class)
internal fun downloadDataSources(cache: Cache, upstream: DataSource.Factory): CacheDataSource.Factory =
    CacheDataSource.Factory()
        .setCache(cache)
        .setUpstreamDataSourceFactory(upstream)
        .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)

/**
 * Plays an HLS station with the HLS source and anything else, the songs and the plain streams, with
 * the progressive one. [songs] is the progressive factory, set up by the player (the interval at
 * which it checks whether to go on loading); every other setting of the player goes to it.
 */
@OptIn(UnstableApi::class)
internal class RoutingMediaSourceFactory(
    songs: ProgressiveMediaSource.Factory,
    private val hls: HlsMediaSource.Factory,
) : MediaSource.Factory by songs {

    private val progressive: MediaSource.Factory = songs

    override fun getSupportedTypes(): IntArray = intArrayOf(C.CONTENT_TYPE_OTHER, C.CONTENT_TYPE_HLS)

    override fun createMediaSource(mediaItem: MediaItem): MediaSource =
        if (mediaItem.localConfiguration?.mimeType == MimeTypes.APPLICATION_M3U8)
            hls.createMediaSource(mediaItem)
        else
            progressive.createMediaSource(mediaItem)
}
