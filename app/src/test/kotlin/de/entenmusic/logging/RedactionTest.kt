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
package de.entenmusic.logging

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RedactionTest {

    @Test
    fun `query parameters with credentials are redacted`() {
        val out = redact("https://example.org/a?token=abc123&q=enten")
        assertEquals("https://example.org/a?token=<redacted>&q=enten", out)
    }

    @Test
    fun `user info in an address is redacted`() {
        assertEquals("https://<redacted>@host/x", redact("https://user:pw@host/x"))
    }

    @Test
    fun `cookie headers are redacted`() {
        assertEquals("Cookie: <redacted>", redact("Cookie: SID=secret"))
    }

    @Test
    fun `secret headers are recognised`() {
        assertTrue(isSecretHeader("Authorization"))
        assertTrue(isSecretHeader("X-Goog-AuthUser"))
        assertFalse(isSecretHeader("Accept"))
    }
}
