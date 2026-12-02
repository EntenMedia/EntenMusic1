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

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import de.entenmusic.account.AccountScreen
import de.entenmusic.account.YouTubeSignInScreen
import de.entenmusic.ui.EntenTheme
import de.entenmusic.ui.StatusScreen

/** The screens there are until the real navigation comes in step 6. */
private enum class Screen { HOME, ACCOUNT, SIGN_IN }

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EntenTheme {
                var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
                BackHandler(enabled = screen == Screen.ACCOUNT) { screen = Screen.HOME }

                when (screen) {
                    Screen.HOME -> StatusScreen(onOpenAccount = { screen = Screen.ACCOUNT })

                    Screen.ACCOUNT -> AccountScreen(
                        onBack = { screen = Screen.HOME },
                        onSignIn = { screen = Screen.SIGN_IN },
                    )

                    Screen.SIGN_IN -> YouTubeSignInScreen(
                        onBack = { screen = Screen.ACCOUNT },
                        onSignedIn = { screen = Screen.ACCOUNT },
                    )
                }
            }
        }
    }
}
