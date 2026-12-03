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
package de.entenmusic.backup

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/** What a backup says about itself. */
data class BackupMeta(val databaseVersion: Int, val appVersion: String, val createdAtMillis: Long) {

    fun toText() = "format=1\ndatabaseVersion=$databaseVersion\napp=$appVersion\ncreated=$createdAtMillis\n"

    companion object {
        fun parse(text: String): BackupMeta? {
            val values = text.lineSequence().mapNotNull { line ->
                line.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] }
            }.toMap()
            if (values["format"] != "1") return null
            return BackupMeta(
                databaseVersion = values["databaseVersion"]?.toIntOrNull() ?: return null,
                appVersion = values["app"].orEmpty(),
                createdAtMillis = values["created"]?.toLongOrNull() ?: return null,
            )
        }
    }
}

/** A backup laid out in a folder, [meta] read. */
class UnpackedBackup(val meta: BackupMeta, val database: File, val preferences: File)

/**
 * A backup is a ZIP with `meta.txt`, `database.db` and the preference files under `prefs/`, by the
 * paths [de.entenmusic.backup.BackupArchive.PREFS] describes. Unpacking takes only these, and
 * never writes outside the target folder.
 */
object BackupArchive {

    const val META = "meta.txt"
    const val DATABASE = "database.db"
    const val PREFS = "prefs/"

    /** Most a backup may unpack to, a guard against a file made to fill the storage. */
    const val MAX_UNPACKED_BYTES = 1L shl 30

    fun pack(meta: BackupMeta, database: File, preferences: Map<String, File>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            zip.put(META, meta.toText().toByteArray())
            zip.put(DATABASE, database.readBytes())
            preferences.toSortedMap().forEach { (path, file) -> zip.put(PREFS + path, file.readBytes()) }
        }
        return out.toByteArray()
    }

    /**
     * @param isPreferencePath whether a path under `prefs/` is one the app restores
     * @throws IOException when the archive is not a backup, has no database, or is too big
     */
    fun unpack(bytes: ByteArray, target: File, isPreferencePath: (String) -> Boolean): UnpackedBackup {
        target.deleteRecursively()
        target.mkdirs()
        val root = target.canonicalFile
        var meta: BackupMeta? = null
        var total = 0L

        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry: ZipEntry = zip.nextEntry ?: break
                if (entry.isDirectory) continue
                val data = zip.readCapped(MAX_UNPACKED_BYTES - total)
                total += data.size

                when {
                    entry.name == META -> meta = BackupMeta.parse(String(data))
                    entry.name == DATABASE -> File(root, DATABASE).writeBytes(data)
                    entry.name.startsWith(PREFS) -> {
                        val path = entry.name.removePrefix(PREFS)
                        // Anything else in the archive is ignored, not written
                        if (!isPreferencePath(path)) continue
                        val file = File(root, PREFS + path).canonicalFile
                        if (!file.path.startsWith(root.path + File.separator)) {
                            throw IOException("An entry leaves the folder")
                        }
                        file.parentFile?.mkdirs()
                        file.writeBytes(data)
                    }
                }
            }
        }
        val database = File(root, DATABASE)
        if (meta == null) throw IOException("The backup has no readable meta.txt")
        if (!database.isFile) throw IOException("The backup has no database")
        return UnpackedBackup(meta!!, database, File(root, PREFS))
    }

    private fun ZipOutputStream.put(name: String, data: ByteArray) {
        putNextEntry(ZipEntry(name))
        write(data)
        closeEntry()
    }

    private fun ZipInputStream.readCapped(limit: Long): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var size = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            size += read
            if (size > limit) throw IOException("The backup unpacks to more than the allowed size")
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }
}
