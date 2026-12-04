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

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeminiCloudModelTest {

    @Test
    fun theRequestHoldsThePromptAndEscapesIt() {
        assertEquals(
            """{"contents":[{"parts":[{"text":"Sag \"Hi\"\nbitte"}]}]}""",
            GeminiCloudModel.requestBody("Sag \"Hi\"\nbitte"),
        )
    }

    @Test
    fun theAnswerIsTheTextOfTheFirstCandidate() {
        val body = """{"candidates":[{"content":{"parts":[{"text":"Hallo "},{"text":"Welt"}],"role":"model"}}]}"""
        assertEquals("Hallo Welt", GeminiCloudModel.parseAnswer(body))
    }

    @Test
    fun aBlockedOrEmptyAnswerIsNull() {
        assertNull(GeminiCloudModel.parseAnswer("""{"promptFeedback":{"blockReason":"SAFETY"}}"""))
        assertNull(GeminiCloudModel.parseAnswer("""{"candidates":[{"content":{"parts":[{"text":"  "}]}}]}"""))
        assertNull(GeminiCloudModel.parseAnswer("kein json"))
    }

    @Test
    fun theErrorMessageIsRead() {
        assertEquals(
            "API key not valid",
            GeminiCloudModel.parseError("""{"error":{"code":400,"message":"API key not valid","status":"INVALID_ARGUMENT"}}"""),
        )
        assertNull(GeminiCloudModel.parseError("<html>"))
    }

    private class Fake(var status: ModelStatus, val answer: String) : EnteLanguageModel {
        override suspend fun status() = status
        override fun download(): Flow<ModelDownload> = emptyFlow()
        override suspend fun generate(prompt: String) = answer
    }

    @Test
    fun theDeviceModelComesFirst() = runBlocking {
        val model = FallbackLanguageModel(Fake(ModelStatus.AVAILABLE, "gerät"), Fake(ModelStatus.AVAILABLE, "online"))
        assertEquals(ModelStatus.AVAILABLE, model.status())
        assertEquals("gerät", model.generate("x"))
        assertFalse(model.isOnline())
    }

    @Test
    fun withoutADeviceModelTheOnlineOneTakesOver() = runBlocking {
        val model = FallbackLanguageModel(Fake(ModelStatus.UNAVAILABLE, "gerät"), Fake(ModelStatus.AVAILABLE, "online"))
        assertEquals(ModelStatus.AVAILABLE, model.status())
        assertEquals("online", model.generate("x"))
        assertTrue(model.isOnline())
    }

    @Test
    fun withNeitherThereIsNoModel() = runBlocking {
        val model = FallbackLanguageModel(Fake(ModelStatus.UNAVAILABLE, "gerät"), Fake(ModelStatus.UNAVAILABLE, "online"))
        assertEquals(ModelStatus.UNAVAILABLE, model.status())
        assertFalse(model.isOnline())
    }

    @Test
    fun aDeviceModelStillToDownloadIsNotReplacedByTheOnlineOne() = runBlocking {
        val model = FallbackLanguageModel(Fake(ModelStatus.DOWNLOADABLE, "gerät"), Fake(ModelStatus.AVAILABLE, "online"))
        assertEquals(ModelStatus.DOWNLOADABLE, model.status())
    }
}
