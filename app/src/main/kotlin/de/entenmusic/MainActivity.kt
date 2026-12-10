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

import de.entenmusic.library.RemoteNavigator
import de.entenmusic.playback.OpenWith
import de.entenmusic.playback.PictureInPicture
import de.entenmusic.playback.PipPlayer
import de.entenmusic.library.RemoteKind
import de.entenmusic.library.YouTubePlaylistsScreen
import de.entenmusic.debuglog.DebugLogScreen // DEBUGLOG-TEMP
import de.entenmusic.debuglog.DebugLog // DEBUGLOG-TEMP
import android.Manifest
import android.os.Build
import android.app.SearchManager
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.util.Rational
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import de.entenmusic.account.OpenSubsonicScreen
import de.entenmusic.account.AccountScreen
import de.entenmusic.account.YouTubeSignInScreen
import de.entenmusic.library.FavoritesScreen
import de.entenmusic.library.PlaylistDetailScreen
import de.entenmusic.library.PlaylistsScreen
import de.entenmusic.library.RemoteListScreen
import de.entenmusic.playback.PlayerConnection
import de.entenmusic.ui.NowPlayingBar
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import de.entenmusic.charts.ChartsScreen
import de.entenmusic.alarm.AlarmScreen
import de.entenmusic.backup.BackupScreen
import de.entenmusic.profile.ProfilesScreen
import de.entenmusic.ente.EnteScreen
import de.entenmusic.update.UpdateScreen
import de.entenmusic.importing.ImportScreen
import de.entenmusic.radio.RadioScreen
import de.entenmusic.ui.EntenTheme
import de.entenmusic.home.HomeOrderScreen
import de.entenmusic.ui.isTelevision
import de.entenmusic.ui.TvFocusIndication
import de.entenmusic.ui.TV_SCALE
import androidx.compose.ui.unit.Density
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.LocalIndication
import org.koin.compose.koinInject
import me.knighthat.kreate3.database.ActiveUser
import de.entenmusic.ui.ThemeSettings
import de.entenmusic.ui.AppearanceSettings
import de.entenmusic.ui.LocalIconOnly
import de.entenmusic.ui.ThemeChoice
import de.entenmusic.ui.ProfileScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.activity.SystemBarStyle
import android.graphics.Color
import de.entenmusic.ui.StatusScreen
import de.entenmusic.smarthome.SmartHomeScreen
import de.entenmusic.settings.SettingsScreen
import de.entenmusic.ente.CloudAiScreen
import de.entenmusic.playback.PlayerScreen
import de.entenmusic.playback.PlayerSettings
import androidx.lifecycle.lifecycleScope
import de.entenmusic.playback.VoiceSearch
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/** The screens there are until the real navigation comes in step 6. */
private enum class Screen { HOME, ACCOUNT, SIGN_IN, PLAYLISTS, PLAYLIST, RADIO, CHARTS, IMPORT, ENTE, UPDATE, BACKUP, PROFILES, ALARM, PLAYER, SMARTHOME, SETTINGS, CLOUDAI, HOMEORDER, DEBUGLOG, REMOTE, FAVORITES, YTPLAYLISTS, HISTORY, SUBSONIC }

class MainActivity : ComponentActivity() {

    private val player: PlayerConnection by inject()
    private val voice: VoiceSearch by inject()
    private val openWith: OpenWith by inject()
    private val pip: PictureInPicture by inject()

    private fun pipParams(autoEnter: Boolean): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(Rational(16, 9))
            .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setAutoEnterEnabled(autoEnter) }
            .build()

    // Before Android 12 the window is opened by hand when the user leaves
    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && pip.ready.value && !isInPictureInPictureMode) {
            try {
                enterPictureInPictureMode(pipParams(false))
            } catch (_: IllegalStateException) {
                // The device doesn't allow it, the app just goes to the background
            }
        }
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        pip.setActive(isInPictureInPictureMode)
    }
    private val playerSettings: PlayerSettings by inject()

    /** Without the permission the player still plays, only its notification is not shown. */
    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    /** The Assistant's "play … on EntenMusic": searches and plays what was asked for. */
    private fun playFromSearch(intent: Intent?) {
        if (intent?.action != MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH) return
        val query = intent.getStringExtra(SearchManager.QUERY)?.takeIf { it.isNotBlank() } ?: return
        lifecycleScope.launch {
            val songs = try {
                voice.find(query)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                emptyList()
            }
            player.play(songs, 0)
        }
    }

    /** A file or a link of YouTube Music that another app opens with EntenMusic. */
    private fun openFromOutside(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        lifecycleScope.launch {
            try {
                openWith.handle(intent)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // What can't be opened is left, the app stays as it was
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        playFromSearch(intent)
        openFromOutside(intent)
    }

    override fun onStart() {
        super.onStart()
        player.connect()
    }

    override fun onStop() {
        player.disconnect()
        super.onStop()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lifecycleScope.launch {
            pip.ready.collect { ready ->
                if (packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) setPictureInPictureParams(pipParams(ready))
            }
        }
        if (savedInstanceState == null) {
            playFromSearch(intent)
            openFromOutside(intent)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            val themes = koinInject<ThemeSettings>()
            val activeUser = koinInject<ActiveUser>()
            val choice by themes.choice.collectAsStateWithLifecycle(ThemeChoice.DEFAULT)
            val appearance = koinInject<AppearanceSettings>()
            val font by appearance.font.collectAsStateWithLifecycle()
            val contrast by appearance.contrast.collectAsStateWithLifecycle()
            val iconOnly by appearance.iconOnly.collectAsStateWithLifecycle()
            val profileId by activeUser.id.collectAsStateWithLifecycle()

            // The bar icons follow the app's theme, not the system's
            DisposableEffect(choice) {
                val style = if (choice.isLight) SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                else SystemBarStyle.dark(Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }

            // On a television everything is drawn bigger and the focus of the remote is framed
            val tv = remember { isTelevision(this@MainActivity) }
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides if (tv) Density(density.density * TV_SCALE, density.fontScale) else density,
                LocalIndication provides if (tv) TvFocusIndication else LocalIndication.current,
                LocalIconOnly provides iconOnly,
            ) {
            EntenTheme(choice, font, contrast) {
              ProfileScope(profileId) {
                var screen by rememberSaveable { mutableStateOf(Screen.HOME) }
                var playlistId by rememberSaveable { mutableStateOf(0L) }
                // Back from a playlist leads where it was opened: the home screen or the list of playlists
                var playlistReturn by rememberSaveable { mutableStateOf(Screen.PLAYLISTS) }
                // Where the back button of the player leads: the screen a song was started on
                // The playlist or album of YouTube Music on show: what it is, shown before it plays
                var remoteKind by rememberSaveable { mutableStateOf(RemoteKind.PLAYLIST.name) }
                var remoteReturn by rememberSaveable { mutableStateOf(Screen.HOME) }
                var remoteId by rememberSaveable { mutableStateOf("") }
                var remoteTitle by rememberSaveable { mutableStateOf("") }
                var remoteImage by rememberSaveable { mutableStateOf<String?>(null) }
                val navigator = koinInject<RemoteNavigator>()
                LaunchedEffect(navigator) {
                    navigator.target.collect { target ->
                        if (target != null) {
                            remoteKind = target.kind.name
                            remoteId = target.id
                            remoteTitle = target.title
                            remoteImage = target.image
                            remoteReturn = screen
                            screen = Screen.REMOTE
                            navigator.consumed()
                        }
                    }
                }
                var playerReturn by rememberSaveable { mutableStateOf(Screen.HOME) }
                LaunchedEffect(screen) { DebugLog.i("Screen", screen.name) } // DEBUGLOG-TEMP
                // Starting a song shows the player with its cover, as the user asked for
                LaunchedEffect(Unit) {
                    player.playStarted.collect {
                        if (screen != Screen.PLAYER && playerSettings.openOnPlay) {
                            playerReturn = screen
                            screen = Screen.PLAYER
                        }
                    }
                }
                // What belongs to the settings goes back to them, the other screens to the home screen
                val settingsChildren = setOf(
                    Screen.ACCOUNT, Screen.PROFILES, Screen.ALARM, Screen.BACKUP,
                    Screen.UPDATE, Screen.SMARTHOME, Screen.SUBSONIC, Screen.CLOUDAI, Screen.HOMEORDER, Screen.DEBUGLOG, // DEBUGLOG-TEMP
                )
                BackHandler(enabled = screen in settingsChildren) { screen = Screen.SETTINGS }
                // The import is opened from the settings and from the playlists, back leads where it came from
                var importReturn by rememberSaveable { mutableStateOf(Screen.SETTINGS) }
                BackHandler(enabled = screen == Screen.YTPLAYLISTS) { screen = Screen.PLAYLISTS }
                BackHandler(enabled = screen == Screen.IMPORT) { screen = importReturn }
                BackHandler(
                    enabled = screen in setOf(Screen.PLAYLISTS, Screen.RADIO, Screen.CHARTS, Screen.ENTE, Screen.SETTINGS, Screen.FAVORITES, Screen.HISTORY),
                ) { screen = Screen.HOME }
                BackHandler(enabled = screen == Screen.PLAYER) { screen = playerReturn }
                BackHandler(enabled = screen == Screen.REMOTE) { screen = remoteReturn }
                BackHandler(enabled = screen == Screen.PLAYLIST) { screen = playlistReturn }

                val playerState by player.state.collectAsStateWithLifecycle()
                val showBar = playerState.hasMedia && screen != Screen.HOME && screen != Screen.PLAYER &&
                    screen != Screen.SIGN_IN
                Box(Modifier.fillMaxSize()) {
                Column(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .weight(1f)
                        .then(if (showBar) Modifier.consumeWindowInsets(WindowInsets.navigationBars) else Modifier),
                ) {
                when (screen) {
                    Screen.HOME -> StatusScreen(
                        onOpenPlaylists = { screen = Screen.PLAYLISTS },
                        onOpenRadio = { screen = Screen.RADIO },
                        onOpenCharts = { screen = Screen.CHARTS },
                        onOpenFavorites = { screen = Screen.FAVORITES },
                        onOpenHistory = { screen = Screen.HISTORY },
                        onOpenEnte = { screen = Screen.ENTE },
                        onOpenSettings = { screen = Screen.SETTINGS },
                        onOpenRemote = { album, id, title, image ->
                            remoteKind = (if (album) RemoteKind.ALBUM else RemoteKind.PLAYLIST).name
                            remoteReturn = Screen.HOME
                            remoteId = id
                            remoteTitle = title
                            remoteImage = image
                            screen = Screen.REMOTE
                        },
                        onOpenPlayer = {
                            playerReturn = Screen.HOME
                            screen = Screen.PLAYER
                        },
                        onOpenPlaylist = {
                            playlistId = it
                            playlistReturn = Screen.HOME
                            screen = Screen.PLAYLIST
                        },
                    )

                    Screen.PLAYER -> PlayerScreen(onBack = { screen = playerReturn })

                    Screen.SMARTHOME -> SmartHomeScreen(onBack = { screen = Screen.SETTINGS })

                    Screen.SUBSONIC -> OpenSubsonicScreen(onBack = { screen = Screen.SETTINGS })

                    Screen.ALARM -> AlarmScreen(onBack = { screen = Screen.SETTINGS })

                    Screen.PROFILES -> ProfilesScreen(onBack = { screen = Screen.SETTINGS })

                    Screen.BACKUP -> BackupScreen(onBack = { screen = Screen.SETTINGS })

                    Screen.UPDATE -> UpdateScreen(onBack = { screen = Screen.SETTINGS })

                    Screen.ENTE -> EnteScreen(onBack = { screen = Screen.HOME })

                    Screen.CLOUDAI -> CloudAiScreen(onBack = { screen = Screen.SETTINGS })
                    Screen.HOMEORDER -> HomeOrderScreen(onBack = { screen = Screen.SETTINGS })

                    Screen.DEBUGLOG -> DebugLogScreen(onBack = { screen = Screen.SETTINGS }) // DEBUGLOG-TEMP

                    Screen.SETTINGS -> SettingsScreen(
                        onBack = { screen = Screen.HOME },
                        onOpenAccount = { screen = Screen.ACCOUNT },
                        onOpenProfiles = { screen = Screen.PROFILES },
                        onOpenAlarm = { screen = Screen.ALARM },
                        onOpenBackup = { screen = Screen.BACKUP },
                        onOpenImport = {
                            importReturn = Screen.SETTINGS
                            screen = Screen.IMPORT
                        },
                        onOpenCloudAi = { screen = Screen.CLOUDAI },
                        onOpenHomeOrder = { screen = Screen.HOMEORDER },
                        onOpenSmartHome = { screen = Screen.SMARTHOME },
                        onOpenSubsonic = { screen = Screen.SUBSONIC },
                        onOpenUpdate = { screen = Screen.UPDATE },
                        onOpenDebugLog = { screen = Screen.DEBUGLOG }, // DEBUGLOG-TEMP
                    )

                    Screen.IMPORT -> ImportScreen(onBack = { screen = importReturn })

                    Screen.FAVORITES -> FavoritesScreen(onBack = { screen = Screen.HOME })
                    Screen.HISTORY -> de.entenmusic.library.HistoryScreen(onBack = { screen = Screen.HOME })

                    Screen.REMOTE -> RemoteListScreen(
                        kind = RemoteKind.valueOf(remoteKind),
                        id = remoteId,
                        title = remoteTitle,
                        image = remoteImage,
                        onBack = { screen = remoteReturn },
                    )

                    Screen.CHARTS -> ChartsScreen(onBack = { screen = Screen.HOME })

                    Screen.RADIO -> RadioScreen(onBack = { screen = Screen.HOME })

                    Screen.YTPLAYLISTS -> YouTubePlaylistsScreen(onBack = { screen = Screen.PLAYLISTS })

                    Screen.PLAYLISTS -> PlaylistsScreen(
                        onBack = { screen = Screen.HOME },
                        onOpenYouTube = { screen = Screen.YTPLAYLISTS },
                        onOpenImport = {
                            importReturn = Screen.PLAYLISTS
                            screen = Screen.IMPORT
                        },
                        onOpen = {
                            playlistId = it
                            playlistReturn = Screen.PLAYLISTS
                            screen = Screen.PLAYLIST
                        },
                    )

                    Screen.PLAYLIST -> PlaylistDetailScreen(
                        playlistId = playlistId,
                        onBack = { screen = playlistReturn },
                    )

                    Screen.ACCOUNT -> AccountScreen(
                        onBack = { screen = Screen.SETTINGS },
                        onSignIn = { screen = Screen.SIGN_IN },
                    )

                    Screen.SIGN_IN -> YouTubeSignInScreen(
                        onBack = { screen = Screen.ACCOUNT },
                        onSignedIn = { screen = Screen.ACCOUNT },
                    )
                }
                }
                if (showBar) NowPlayingBar(playerState, player) {
                    playerReturn = screen
                    screen = Screen.PLAYER
                }
                }
                // The small window shows only the cover and the line that is sung
                val inPip by pip.active.collectAsStateWithLifecycle()
                if (inPip) PipPlayer()
                }
              }
            }
            }
        }
    }
}
