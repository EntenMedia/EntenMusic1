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

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignInPagesTest {

    @Test
    fun `https pages of google and youtube are allowed`() {
        assertTrue(SignInPages.allows("https", "accounts.google.com"))
        assertTrue(SignInPages.allows("https", "music.youtube.com"))
        assertTrue(SignInPages.allows("https", "YouTube.com"))
        assertTrue(SignInPages.allows("https", "accounts.google.de"))
        assertTrue(SignInPages.allows("https", "www.google.co.uk"))
        assertTrue(SignInPages.allows("https", "lh3.googleusercontent.com"))
    }

    @Test
    fun `other hosts, look-alikes and other schemes are not`() {
        assertFalse(SignInPages.allows("https", "example.com"))
        assertFalse(SignInPages.allows("https", "google.com.evil.example"))
        assertFalse(SignInPages.allows("https", "notgoogle.com"))
        assertFalse(SignInPages.allows("https", "google.evil.example"))
        assertFalse(SignInPages.allows("https", "evilgoogle.de"))
        assertFalse(SignInPages.allows("http", "accounts.google.com"))
        assertFalse(SignInPages.allows("intent", "accounts.google.com"))
        assertFalse(SignInPages.allows("https", null))
    }
}
