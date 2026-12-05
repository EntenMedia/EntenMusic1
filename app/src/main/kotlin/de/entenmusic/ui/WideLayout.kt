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
package de.entenmusic.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo

/** From this width in dp on, a screen has room for two columns: tablets, a phone on its side, TVs. */
const val WIDE_MIN_DP = 840

/** Whether the screen is wide enough for two columns, a television always is. */
fun isWide(screenWidthDp: Int, television: Boolean): Boolean = television || screenWidthDp >= WIDE_MIN_DP

/** [isWide] for the screen the app is on now, it follows a turn of the device. */
@Composable
fun rememberIsWide(): Boolean {
    val context = LocalContext.current
    val television = remember(context) { isTelevision(context) }
    // The window's width in dp as the app draws it, which follows a turn and a split screen
    val widthDp = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp().value }
    return isWide(widthDp.toInt(), television)
}
