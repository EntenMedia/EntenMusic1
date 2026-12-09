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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrustedControllersTest {

    private val own = "de.entenmusic"

    @Test
    fun `the app itself, the system and the known media clients may connect`() {
        assertTrue(TrustedControllers.allows(own, trusted = false, ownPackage = own))
        assertTrue(TrustedControllers.allows("some.other", trusted = true, ownPackage = own))
        assertTrue(TrustedControllers.allows("com.google.android.projection.gearhead", false, own))
        assertTrue(TrustedControllers.allows("com.android.systemui", false, own))
    }

    @Test
    fun `any other app is turned away`() {
        assertFalse(TrustedControllers.allows("com.evil.app", trusted = false, ownPackage = own))
        assertFalse(TrustedControllers.allows("de.entenmusic.fake", trusted = false, ownPackage = own))
    }
}
