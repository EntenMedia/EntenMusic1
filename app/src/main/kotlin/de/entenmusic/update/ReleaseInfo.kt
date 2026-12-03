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
package de.entenmusic.update

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * The newest release as GitHub's API tells it.
 *
 * @property apkUrl the `.apk` of the release
 * @property sha256Url the `.sha256` file next to it, which the release workflow writes
 */
data class ReleaseInfo(
    val tag: String,
    val version: AppVersion,
    val notes: String,
    val apkName: String,
    val apkUrl: String,
    val apkSize: Long,
    val sha256Url: String,
) {

    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        /**
         * @return `null` when the answer is no release with both an APK and its `.sha256`: the
         * app doesn't install without a checksum to compare
         */
        fun parse(text: String): ReleaseInfo? {
            val root = try {
                json.parseToJsonElement(text) as? JsonObject
            } catch (_: Exception) {
                null
            } ?: return null

            if (root["draft"]?.jsonPrimitive?.boolean == true) return null
            val tag = root["tag_name"]?.jsonPrimitive?.contentOrNull ?: return null
            val version = AppVersion.parse(tag) ?: return null
            val assets = (root["assets"] as? JsonArray)?.map { it.jsonObject }.orEmpty()

            val apk = assets.firstOrNull { it.name().endsWith(".apk", ignoreCase = true) } ?: return null
            val checksum = assets.firstOrNull { it.name() == apk.name() + ".sha256" } ?: return null
            return ReleaseInfo(
                tag = tag,
                version = version,
                notes = root["body"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                apkName = apk.name(),
                apkUrl = apk["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return null,
                apkSize = apk["size"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: -1L,
                sha256Url = checksum["browser_download_url"]?.jsonPrimitive?.contentOrNull ?: return null,
            )
        }

        private fun JsonObject.name() = this["name"]?.jsonPrimitive?.contentOrNull.orEmpty()
    }
}
