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

package de.entenmusic.account

import androidx.core.net.toUri
import coil3.ImageLoader
import coil3.Uri
import coil3.decode.DataSource
import coil3.decode.ImageSource
import coil3.fetch.FetchResult
import coil3.fetch.Fetcher
import coil3.fetch.SourceFetchResult
import coil3.request.Options
import me.knighthat.kreate3.provider.opensubsonic.OpenSubsonicProvider
import okio.Buffer

/**
 * Loads the covers of the OpenSubsonic server: their address holds no sign in, the provider adds it
 * and loads the picture through the client that trusts what the person chose to trust. An address
 * that isn't a cover of the server set now is left to the other fetchers.
 */
class ServerCoverFetcher(
    private val provider: OpenSubsonicProvider,
    private val address: android.net.Uri,
    private val options: Options,
) : Fetcher {

    override suspend fun fetch(): FetchResult? {
        val bytes = provider.cover(address, EDGE_PX) ?: return null
        return SourceFetchResult(
            source = ImageSource(Buffer().write(bytes), options.fileSystem),
            mimeType = null,
            dataSource = DataSource.NETWORK,
        )
    }

    class Factory(private val provider: OpenSubsonicProvider) : Fetcher.Factory<Uri> {
        override fun create(data: Uri, options: Options, imageLoader: ImageLoader): Fetcher? {
            val address = data.toString().toUri()
            return if (provider.isCoverOfServer(address)) ServerCoverFetcher(provider, address, options) else null
        }
    }

    private companion object {
        /** Covers are asked at this edge, the lists show them small and the player at a few hundred pixels. */
        const val EDGE_PX = 600
    }
}
