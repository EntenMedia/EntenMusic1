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

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Dark background with blue, gold and orange accents, see docs/ARCHITECTURE.md. */
object EntenColors {
    val Background = Color(0xFF0B1020)
    val Surface = Color(0xFF141B30)
    val SurfaceVariant = Color(0xFF1E2744)
    val Blue = Color(0xFF4C8DFF)
    val Gold = Color(0xFFF5B82E)
    val Orange = Color(0xFFFF8A3D)
    val OnDark = Color(0xFFEAF0FF)
    val OnDarkMuted = Color(0xFFA7B3D1)
    val Error = Color(0xFFFF6B6B)
}

private val EntenDarkColors = darkColorScheme(
    primary = EntenColors.Blue,
    onPrimary = Color(0xFF00102E),
    secondary = EntenColors.Gold,
    onSecondary = Color(0xFF261A00),
    tertiary = EntenColors.Orange,
    onTertiary = Color(0xFF2B1000),
    background = EntenColors.Background,
    onBackground = EntenColors.OnDark,
    surface = EntenColors.Surface,
    onSurface = EntenColors.OnDark,
    surfaceVariant = EntenColors.SurfaceVariant,
    onSurfaceVariant = EntenColors.OnDarkMuted,
    error = EntenColors.Error,
)

/** The app is dark only, which also saves power on OLED screens. */
@Composable
fun EntenTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = EntenDarkColors, content = content)
}
