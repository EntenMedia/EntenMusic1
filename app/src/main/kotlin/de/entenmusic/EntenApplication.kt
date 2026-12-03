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
package de.entenmusic

import android.app.Application
import co.touchlab.kermit.Logger
import de.entenmusic.backup.PendingRestore
import co.touchlab.kermit.Severity
import me.knighthat.kreate3.database.databaseModule
import me.knighthat.kreate3.preferences.preferencesModule
import me.knighthat.kreate3.provider.providerModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class EntenApplication : Application() {

    override fun onCreate() {
        super.onCreate()

        // Release builds keep the log short, saves work and keeps less on the device
        Logger.setMinSeverity(if (BuildConfig.DEBUG) Severity.Debug else Severity.Info)

        // A backup waiting from the last run goes in first, before anything opens the data
        PendingRestore.applyIfAny(this)

        startKoin {
            androidContext(this@EntenApplication)
            modules(
                coreModule,
                databaseModule,
                preferencesModule,
                networkModule,
                providerModule,
                uiModule,
            )
        }
    }
}
