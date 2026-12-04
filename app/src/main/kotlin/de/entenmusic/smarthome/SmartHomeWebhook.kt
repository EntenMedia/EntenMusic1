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

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

/**
 * Tells the user's smart home what the player does, by sending a JSON message with a POST to a
 * webhook address the user entered (Home Assistant's `/api/webhook/<id>`, Node-RED, IFTTT Webhooks
 * and the like). That is the whole of it: the app is no device that Google Home, Alexa or Matter
 * could find, and it doesn't control devices itself, the smart home's own automation does that
 * with the message.
 *
 * Only `https` addresses are used, Android blocks plain `http` for apps and the message names the
 * songs that are played.
 */
class SmartHomeWebhook(
    private val http: OkHttpClient,
    private val settings: SmartHomeSettings,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** Sends the event in the background, nothing happens when the webhook is off or its address is no good. */
    fun notify(event: String, title: String?, artist: String?, playing: Boolean) {
        if (!settings.enabled) return
        val url = settings.url.takeIf(::isValidUrl) ?: return
        scope.launch { runCatching { post(url, payload(event, title, artist, playing)) } }
    }

    /** Sends a test message, `null` when the address answered with success, otherwise what went wrong. */
    suspend fun test(url: String): String? = withContext(Dispatchers.IO) {
        if (!isValidUrl(url)) return@withContext "Die Adresse muss mit https:// beginnen."
        try {
            post(url, payload("test", "EntenMusic", "Testnachricht", playing = false))
            null
        } catch (e: Exception) {
            e.message ?: e.javaClass.simpleName
        }
    }

    private fun post(url: String, body: String) {
        val request = Request.Builder()
            .url(url)
            .post(body.toRequestBody(JSON))
            .build()
        http.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw java.io.IOException("HTTP ${response.code}")
        }
    }

    companion object {
        private val JSON = "application/json".toMediaType()

        fun isValidUrl(url: String): Boolean {
            val parsed = url.toHttpUrlOrNull() ?: return false
            return parsed.isHttps && parsed.host.isNotEmpty()
        }

        /** `event` is `play`, `pause`, `song` (the song changed) or `test`. */
        fun payload(event: String, title: String?, artist: String?, playing: Boolean): String =
            buildJsonObject {
                put("source", "EntenMusic")
                put("event", event)
                put("playing", playing)
                put("title", title.orEmpty())
                put("artist", artist.orEmpty())
            }.toString()
    }
}
