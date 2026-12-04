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

/**
 * The rule of the sleep timer: after the set time the music is faded out and paused, three minutes
 * before it ends the user is warned once. No Android types and no clock of its own, the caller
 * says what time it is (any steady clock, in milliseconds), so the rule is tested.
 */
class SleepTimer {

    /**
     * What the timer wants now.
     *
     * @property remainingMs time left, never negative
     * @property warn `true` once, at the first [tick] within [WARNING_MS] of the end
     * @property volume what the player's volume should be, `1` until the fade out starts
     * @property finished the time is up, the player pauses and the volume goes back to `1`
     */
    data class Tick(
        val remainingMs: Long,
        val warn: Boolean,
        val volume: Float,
        val finished: Boolean,
    )

    /** When the timer ends, `0` while it is off. */
    var endsAt = 0L
        private set

    val isActive: Boolean
        get() = endsAt != 0L

    private var warned = false

    fun start(now: Long, durationMs: Long) {
        require(durationMs > 0) { "The duration must be positive" }
        endsAt = now + durationMs
        warned = false
    }

    fun cancel() {
        endsAt = 0
        warned = false
    }

    /** `null` while the timer is off. The timer is off again after the tick that [Tick.finished]. */
    fun tick(now: Long): Tick? {
        if (!isActive) return null

        val remaining = (endsAt - now).coerceAtLeast(0)
        if (remaining == 0L) {
            cancel()
            return Tick(0, warn = false, volume = 1f, finished = true)
        }
        val warn = !warned && remaining <= WARNING_MS
        if (warn) warned = true
        val volume = if (remaining >= FADE_MS) 1f else remaining.toFloat() / FADE_MS
        return Tick(remaining, warn, volume, finished = false)
    }

    companion object {
        /**
         * The minutes from the time of day `now` to the next time the clock shows the target, for a
         * timer that ends at a time of day. The target is always ahead: the same minute as now
         * means tomorrow. A part of a minute counts as a whole one, so the timer never ends early.
         */
        fun minutesUntil(
            targetHour: Int, targetMinute: Int,
            nowHour: Int, nowMinute: Int, nowSecond: Int,
        ): Int {
            val target = targetHour * 3600 + targetMinute * 60
            val now = nowHour * 3600 + nowMinute * 60 + nowSecond
            var seconds = target - now
            if (seconds <= 0) seconds += 24 * 3600
            return (seconds + 59) / 60
        }

        const val WARNING_MS = 3 * 60 * 1000L
        const val FADE_MS = 15 * 1000L
    }
}
