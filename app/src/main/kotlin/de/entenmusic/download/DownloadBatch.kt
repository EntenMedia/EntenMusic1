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

/**
 * The songs waiting to be downloaded, one after the other, and how the current round went. A new
 * round starts when songs are added while nothing is waiting or loading. No Android types and no
 * threads of its own, whoever uses it guards it.
 */
class DownloadBatch {

    private val waiting = ArrayDeque<String>()

    /** The song being loaded, `null` between two songs. */
    var active: String? = null
        private set

    var done = 0
        private set

    var failed = 0
        private set

    val queued: Int get() = waiting.size

    val busy: Boolean get() = active != null || waiting.isNotEmpty()

    /** Adds the songs that are neither waiting nor loading and tells how many that were. */
    fun add(ids: Collection<String>): Int {
        if (!busy) {
            done = 0
            failed = 0
        }
        var added = 0
        for (id in ids) {
            if (id != active && id !in waiting) {
                waiting.addLast(id)
                added++
            }
        }
        return added
    }

    /** Takes the next song to load, `null` when none waits. The one loading is not taken again. */
    fun take(): String? {
        if (active != null) return null
        active = waiting.removeFirstOrNull()
        return active
    }

    /** The song being loaded is done, [ok] says whether it came through. */
    fun finish(ok: Boolean) {
        if (active == null) return
        if (ok) done++ else failed++
        active = null
    }

    /** Drops the waiting songs and the one being loaded without counting it as failed. */
    fun cancel() {
        waiting.clear()
        active = null
    }
}
