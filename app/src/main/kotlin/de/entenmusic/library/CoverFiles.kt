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
package de.entenmusic.library

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/** Keeps a picture the user picked in the app's own folder, so it stays when the original goes. */
internal object CoverFiles {

    private const val MAX_BYTES = 12L * 1024 * 1024

    /** @return the address of the copy, `null` when the picture can't be read or is too big */
    suspend fun import(context: Context, source: Uri, name: String): Uri? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "covers").apply { mkdirs() }
            val target = File(dir, "$name-${System.currentTimeMillis()}.img")
            val input = context.contentResolver.openInputStream(source) ?: return@withContext null
            input.use { from -> target.outputStream().use { to -> from.copyTo(to) } }
            if (target.length() > MAX_BYTES) {
                target.delete()
                null
            } else Uri.fromFile(target)
        } catch (_: IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }
}
