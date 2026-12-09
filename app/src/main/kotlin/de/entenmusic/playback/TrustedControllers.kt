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
 * Which apps may connect to the playback service. The service has to be reachable from outside
 * (notification, lock screen, Bluetooth, Android Auto, the Assistant), but not every app on the
 * device should be able to control the player and read the library.
 */
internal object TrustedControllers {

    /** Apps that connect to media apps on purpose and are not "trusted" by the system on every device. */
    private val KNOWN = setOf(
        "com.android.systemui",
        "android",
        "com.google.android.projection.gearhead", // Android Auto
        "com.google.android.googlequicksearchbox", // Assistant
        "com.android.bluetooth", // headsets and car kits
        "com.google.android.wearable.app", // Wear OS
        "com.google.android.apps.automotive.templatehost", // cars with Google built in
    )

    /** `true` for the app itself, controllers the system trusts and the apps in [KNOWN]. */
    fun allows(packageName: String, trusted: Boolean, ownPackage: String): Boolean =
        trusted || packageName == ownPackage || packageName in KNOWN
}
