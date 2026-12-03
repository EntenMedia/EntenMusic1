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

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import de.entenmusic.MainActivity

/**
 * Sets the system alarm for the next time of the alarm.
 *
 * It is an alarm clock alarm: it is exact, rings in Doze and shows in the clock of the system. It
 * needs the permission for exact alarms, which Android 13 and later grant to alarm apps by
 * themselves ([android.Manifest.permission.USE_EXACT_ALARM]). A phone that is switched off doesn't
 * ring, and the alarm is set again after the phone starts, see [AlarmReceiver].
 */
class AlarmScheduler(private val context: Context, private val settings: AlarmSettings) {

    private val manager = context.getSystemService(AlarmManager::class.java)

    /** Sets, or removes, the alarm to match the saved settings. @return when it rings, `null` when off or when Android refuses exact alarms */
    fun reschedule(nowMillis: Long = System.currentTimeMillis()): Long? {
        val config = settings.read()
        if (!config.enabled) {
            manager.cancel(fire())
            return null
        }
        val at = AlarmSchedule.next(config, nowMillis)
        val show = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return try {
            manager.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), fire())
            at
        } catch (_: SecurityException) {
            // Android 12: the permission can be taken away in the settings
            null
        }
    }

    private fun fire(): PendingIntent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, AlarmReceiver::class.java).setAction(AlarmReceiver.ACTION_FIRE),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}
