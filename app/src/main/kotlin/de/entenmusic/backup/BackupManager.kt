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

import android.content.Context
import co.touchlab.kermit.Logger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.knighthat.kreate3.database.DatabaseBackup
import me.knighthat.kreate3.preferences.PreferencesBackup
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/** What reading a backup came to. */
sealed interface StageResult {
    /** Checked and waiting: the app has to start again to put it in place. */
    data class Staged(val meta: BackupMeta) : StageResult
    data object WrongPasswordOrDamaged : StageResult
    data object NotABackup : StageResult

    /** From a newer version of the app, whose database this one can't open. */
    data class TooNew(val backupVersion: Int, val ownVersion: Int) : StageResult
    data object TooLarge : StageResult
}

/**
 * The backup of the app's own data: the database (playlists, history, library, radio stations) and
 * the settings of every profile, in one encrypted file the user keeps.
 *
 * Not in it: the sign-in. Sessions and tokens never leave the device, so the account is signed in
 * again after a restore. Downloaded songs, caches and the pictures behind the playlists are not in
 * it either.
 *
 * A restore can't happen while the app runs, the database is open. [stage] checks the file and
 * puts it aside, [PendingRestore.applyIfAny] moves it in place at the next start.
 */
class BackupManager(
    private val context: Context,
    private val database: DatabaseBackup,
    private val preferences: PreferencesBackup,
    private val appVersion: String,
) {

    /** @throws IOException when the data can't be read or [output] can't be written */
    suspend fun export(output: OutputStream, password: CharArray) = withContext(Dispatchers.IO) {
        val work = File(context.cacheDir, "backup-work").apply { deleteRecursively(); mkdirs() }
        try {
            val db = File(work, "database.db")
            database.export(db)
            val plain = BackupArchive.pack(
                BackupMeta(DatabaseBackup.VERSION, appVersion, System.currentTimeMillis()),
                db,
                preferences.files(),
            )
            output.write(BackupCrypto.encrypt(plain, password))
            output.flush()
        } finally {
            work.deleteRecursively()
        }
    }

    /** Reads, decrypts and checks a backup, and puts it aside when it is fine. */
    suspend fun stage(input: InputStream, password: CharArray): StageResult = withContext(Dispatchers.IO) {
        val data = input.readCapped(MAX_FILE_BYTES) ?: return@withContext StageResult.TooLarge
        val plain = try {
            BackupCrypto.decrypt(data, password)
        } catch (_: BackupCryptoException.NotABackup) {
            return@withContext StageResult.NotABackup
        } catch (_: BackupCryptoException.WrongPasswordOrDamaged) {
            return@withContext StageResult.WrongPasswordOrDamaged
        }

        val target = PendingRestore.directory(context)
        try {
            val unpacked = BackupArchive.unpack(plain, target, preferences::isBackupPath)
            when {
                unpacked.meta.databaseVersion > DatabaseBackup.VERSION -> {
                    target.deleteRecursively()
                    StageResult.TooNew(unpacked.meta.databaseVersion, DatabaseBackup.VERSION)
                }

                !preferences.isRestorable(unpacked.preferences) -> {
                    target.deleteRecursively()
                    StageResult.NotABackup
                }

                else -> StageResult.Staged(unpacked.meta)
            }
        } catch (e: IOException) {
            Logger.w(tag = TAG) { "A backup could not be unpacked: ${e.message}" }
            target.deleteRecursively()
            StageResult.NotABackup
        }
    }

    private fun InputStream.readCapped(limit: Long): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        var size = 0L
        while (true) {
            val read = read(buffer)
            if (read < 0) break
            size += read
            if (size > limit) return null
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private companion object {
        const val TAG = "Backup"
        const val MAX_FILE_BYTES = 256L * 1024 * 1024
    }
}

/**
 * A restore waiting for the next start. It runs in [de.entenmusic.EntenApplication] before anything
 * opens the database or the settings.
 */
object PendingRestore {

    fun directory(context: Context) = File(context.noBackupFilesDir, "pending_restore")

    /** `true` when a backup was put in place. A failure is logged and the waiting files dropped. */
    fun applyIfAny(context: Context): Boolean {
        val dir = directory(context)
        val db = File(dir, BackupArchive.DATABASE)
        val prefs = File(dir, BackupArchive.PREFS)
        if (!db.isFile) {
            dir.deleteRecursively()
            return false
        }
        return try {
            PreferencesBackup(context).restore(prefs)
            DatabaseBackup.restore(context, db)
            Logger.i(tag = "Backup") { "A backup was restored" }
            true
        } catch (e: Exception) {
            Logger.e(tag = "Backup", throwable = e) { "The restore failed" }
            false
        } finally {
            dir.deleteRecursively()
        }
    }
}
