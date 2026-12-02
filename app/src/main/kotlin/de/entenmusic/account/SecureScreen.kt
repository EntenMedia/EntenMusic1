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
package de.entenmusic.account

import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalInspectionMode

private var secureScreens = 0

/**
 * Keeps the screen out of screenshots, screen recordings and the recent apps list while it is
 * shown. The sign in page shows a password field, nothing of it should be captured.
 */
@Composable
fun SecureScreen() {
    if (LocalInspectionMode.current) return
    val window = LocalActivity.current?.window ?: return

    DisposableEffect(window) {
        if (secureScreens++ == 0)
            window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        onDispose {
            if (--secureScreens == 0)
                window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }
}
