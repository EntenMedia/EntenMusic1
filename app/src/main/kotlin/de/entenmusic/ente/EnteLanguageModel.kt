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

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Whether the phone has a language model the Ente can use. */
enum class ModelStatus { UNAVAILABLE, DOWNLOADABLE, DOWNLOADING, AVAILABLE }

sealed interface ModelDownload {
    data object Running : ModelDownload
    data object Done : ModelDownload
    data class Failed(val reason: String?) : ModelDownload
}

/** A language model the Ente can use: the phone's own, or the online one when the user allowed it. */
interface EnteLanguageModel {
    suspend fun status(): ModelStatus
    fun download(): Flow<ModelDownload>

    /** Whether the model runs on a server (the answer then costs mobile data and leaves the phone). */
    suspend fun isOnline(): Boolean = false

    /** The model's answer, `null` when there is none. @throws Exception when the model fails */
    suspend fun generate(prompt: String): String?
}

/**
 * Gemini Nano through Android's AICore (ML Kit GenAI Prompt API, in beta). Only some phones have
 * it, [status] says whether this one does. The model belongs to the system, the app has no
 * copy of it.
 */
class GeminiNanoModel : EnteLanguageModel {

    private val client by lazy { Generation.getClient() }

    override suspend fun status(): ModelStatus = try {
        when (client.checkStatus()) {
            FeatureStatus.AVAILABLE -> ModelStatus.AVAILABLE
            FeatureStatus.DOWNLOADABLE -> ModelStatus.DOWNLOADABLE
            FeatureStatus.DOWNLOADING -> ModelStatus.DOWNLOADING
            else -> ModelStatus.UNAVAILABLE
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        // No AICore, an unlocked phone, or a setup that isn't finished: no model
        ModelStatus.UNAVAILABLE
    }

    override fun download(): Flow<ModelDownload> = client.download().map { status ->
        when (status) {
            is DownloadStatus.DownloadCompleted -> ModelDownload.Done
            is DownloadStatus.DownloadFailed -> ModelDownload.Failed(status.e.message)
            else -> ModelDownload.Running
        }
    }

    override suspend fun generate(prompt: String): String? =
        client.generateContent(prompt).candidates.firstOrNull()?.text
}
