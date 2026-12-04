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
package de.entenmusic.smarthome

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartHomeWebhookTest {

    @Test
    fun onlyHttpsAddressesAreValid() {
        assertTrue(SmartHomeWebhook.isValidUrl("https://ha.example.org/api/webhook/abc"))
        assertFalse(SmartHomeWebhook.isValidUrl("http://homeassistant.local:8123/api/webhook/abc"))
        assertFalse(SmartHomeWebhook.isValidUrl("ftp://example.org"))
        assertFalse(SmartHomeWebhook.isValidUrl("kein link"))
        assertFalse(SmartHomeWebhook.isValidUrl(""))
    }

    @Test
    fun thePayloadIsJsonWithTheSongAndEscapesQuotes() {
        val body = SmartHomeWebhook.payload("song", "Say \"Hi\"", "A & B", playing = true)
        assertEquals(
            """{"source":"EntenMusic","event":"song","playing":true,"title":"Say \"Hi\"","artist":"A & B"}""",
            body,
        )
    }

    @Test
    fun missingNamesBecomeEmptyText() {
        assertEquals(
            """{"source":"EntenMusic","event":"pause","playing":false,"title":"","artist":""}""",
            SmartHomeWebhook.payload("pause", null, null, playing = false),
        )
    }
}
