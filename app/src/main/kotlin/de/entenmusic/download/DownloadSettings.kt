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
import androidx.core.content.edit

/** What the user decided about downloads, in a small file of its own. */
class DownloadSettings(context: Context) {

    private val store = context.applicationContext.getSharedPreferences("downloads", Context.MODE_PRIVATE)

    /** Songs are only downloaded on a network the system does not count as metered. On by default. */
    var wifiOnly: Boolean
        get() = store.getBoolean("wifi_only", true)
        set(value) = store.edit { putBoolean("wifi_only", value) }

    /** What the downloads may take in bytes, `0` is no limit. [DownloadLimit.DEFAULT] by default. */
    var maxBytes: Long
        get() = store.getLong("max_bytes", DownloadLimit.DEFAULT)
        set(value) = store.edit { putLong("max_bytes", value) }
}
