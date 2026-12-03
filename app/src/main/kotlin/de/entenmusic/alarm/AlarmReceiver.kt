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
package de.entenmusic.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import de.entenmusic.playback.PlaybackService

/** Rings the alarm when it is time, and sets it again after a restart of the phone or an update. */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val settings = AlarmSettings(context)
        val scheduler = AlarmScheduler(context, settings)

        when (intent.action) {
            ACTION_FIRE -> {
                val config = settings.read()
                if (!config.enabled) return
                // A single alarm is off after it rang, a weekly one is set for its next day
                if (config.days.isEmpty()) settings.write(config.copy(enabled = false))
                scheduler.reschedule()
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, PlaybackService::class.java).setAction(PlaybackService.ACTION_ALARM),
                )
            }

            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> scheduler.reschedule()
        }
    }

    companion object {
        const val ACTION_FIRE = "de.entenmusic.alarm.FIRE"
    }
}
