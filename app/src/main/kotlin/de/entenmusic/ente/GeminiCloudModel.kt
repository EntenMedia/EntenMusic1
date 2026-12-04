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
package de.entenmusic.ente

import android.net.ConnectivityManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException

/**
 * Google's Gemini API as the Ente's language model, when the phone has none of its own. **The
 * prompt leaves the phone**: the wish and the titles of the songs found for it go to Google, with
 * the user's own key. Only used when the user turned it on, entered a key, and, if chosen, the
 * network isn't metered.
 */
class GeminiCloudModel(
    private val http: OkHttpClient,
    private val settings: CloudAiSettings,
    private val connectivity: ConnectivityManager,
) : EnteLanguageModel {

    override suspend fun status(): ModelStatus =
        if (settings.enabled && settings.apiKey.isNotBlank() && networkAllowed()) ModelStatus.AVAILABLE
        else ModelStatus.UNAVAILABLE

    override fun download(): Flow<ModelDownload> = emptyFlow()

    override suspend fun generate(prompt: String): String? = withContext(Dispatchers.IO) {
        parseAnswer(send(prompt))
    }

    /** `null` when the key and the model answered, otherwise what went wrong, for the settings' test button. */
    suspend fun test(): String? = withContext(Dispatchers.IO) {
        try {
            if (settings.apiKey.isBlank()) return@withContext "Kein Schlüssel eingetragen."
            parseAnswer(send("Antworte mit dem Wort OK."))
            null
        } catch (e: Exception) {
            e.message ?: e.javaClass.simpleName
        }
    }

    private fun networkAllowed(): Boolean {
        if (connectivity.activeNetwork == null) return false
        return !settings.wifiOnly || !connectivity.isActiveNetworkMetered
    }

    private fun send(prompt: String): String {
        val request = Request.Builder()
            .url("$ENDPOINT/${settings.model}:generateContent")
            .header("x-goog-api-key", settings.apiKey)
            .post(requestBody(prompt).toRequestBody(JSON))
            .build()
        return http.newCall(request).execute().use { response ->
            val body = response.body.string()
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}: ${parseError(body) ?: "keine Angabe"}")
            body
        }
    }

    internal companion object {
        private const val ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models"
        private val JSON = "application/json".toMediaType()
        private val json = Json { ignoreUnknownKeys = true }

        fun requestBody(prompt: String): String = buildJsonObject {
            put("contents", buildJsonArray {
                add(buildJsonObject {
                    put("parts", buildJsonArray { add(buildJsonObject { put("text", prompt) }) })
                })
            })
        }.toString()

        /** The text of the first answer, `null` when there is none (a blocked prompt has no candidates). */
        fun parseAnswer(body: String): String? = try {
            json.parseToJsonElement(body).jsonObject["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                ?.get("content")?.jsonObject?.get("parts")?.jsonArray
                ?.mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                ?.joinToString("")
                ?.takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }

        /** The message of an error answer, `null` when the body has none. */
        fun parseError(body: String): String? = try {
            (json.parseToJsonElement(body) as? JsonObject)?.get("error")?.jsonObject
                ?.get("message")?.jsonPrimitive?.contentOrNull
        } catch (_: Exception) {
            null
        }
    }
}

/**
 * The Ente's model: the phone's own (Gemini Nano) first. Only where the phone has none, and only if
 * the user allowed it, the online model takes over. With neither, the Ente stays with her rules.
 */
class FallbackLanguageModel(
    private val device: EnteLanguageModel,
    private val online: EnteLanguageModel,
) : EnteLanguageModel {

    override suspend fun status(): ModelStatus {
        val own = device.status()
        return if (own != ModelStatus.UNAVAILABLE) own else online.status()
    }

    override fun download(): Flow<ModelDownload> = device.download()

    override suspend fun isOnline(): Boolean =
        device.status() == ModelStatus.UNAVAILABLE && online.status() == ModelStatus.AVAILABLE

    override suspend fun generate(prompt: String): String? =
        if (device.status() == ModelStatus.AVAILABLE) device.generate(prompt) else online.generate(prompt)
}
