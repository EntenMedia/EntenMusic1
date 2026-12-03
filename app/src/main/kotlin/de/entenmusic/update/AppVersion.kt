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
package de.entenmusic.update

/**
 * A version like `0.1.0` or the tag `v0.2.1`, compared by its numbers. A tag with a suffix such as
 * `v0.2.0-beta` is older than the same number without it.
 */
class AppVersion private constructor(
    private val numbers: List<Int>,
    private val preRelease: Boolean,
) : Comparable<AppVersion> {

    override fun compareTo(other: AppVersion): Int {
        val size = maxOf(numbers.size, other.numbers.size)
        for (i in 0 until size) {
            val diff = numbers.getOrElse(i) { 0 }.compareTo(other.numbers.getOrElse(i) { 0 })
            if (diff != 0) return diff
        }
        // The release is newer than its own pre-release
        return other.preRelease.compareTo(preRelease)
    }

    override fun equals(other: Any?) = other is AppVersion && compareTo(other) == 0
    override fun hashCode() = numbers.dropLastWhile { it == 0 }.hashCode() * 31 + preRelease.hashCode()
    override fun toString() = numbers.joinToString(".") + if (preRelease) "-pre" else ""

    companion object {
        private val PATTERN = Regex("""^[vV]?(\d+(?:\.\d+)*)(-[0-9A-Za-z.\-]+)?(?:\+.*)?$""")

        /** `null` when [text] is no version, a tag like `latest` can't be compared. */
        fun parse(text: String): AppVersion? {
            val match = PATTERN.matchEntire(text.trim()) ?: return null
            val numbers = match.groupValues[1].split('.').map { it.toIntOrNull() ?: return null }
            return AppVersion(numbers, preRelease = match.groupValues[2].isNotEmpty())
        }
    }
}
