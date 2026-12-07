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
package de.entenmusic.radio

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/** A saved station. [id] is what the player knows it by, see [RadioIds]. */
data class RadioStation(
    val id: String,
    val name: String,
    val url: String,
    val favicon: String? = null,
    val favorite: Boolean = false,
)

/**
 * The saved web radio stations, kept on the device. They are not in the music database: radio is
 * not music in the library, it has no songs and no plays.
 */
class RadioStore(context: Context) {

    private val store = context.getSharedPreferences("radio", Context.MODE_PRIVATE)

    private val _stations = MutableStateFlow(read())
    val stations: StateFlow<List<RadioStation>> = _stations.asStateFlow()

    /**
     * Adds the stations whose address is not saved yet.
     *
     * @return how many were added
     */
    @Synchronized
    fun add(parsed: List<ParsedStation>): Int {
        val known = _stations.value.map { it.url }.toSet()
        val fresh = parsed
            .filter { it.url !in known }
            .map { RadioStation(UUID.randomUUID().toString(), it.name.trim().ifEmpty { it.url }, it.url, it.favicon) }
        if (fresh.isNotEmpty()) save(_stations.value + fresh)
        return fresh.size
    }

    @Synchronized
    fun remove(id: String) = save(_stations.value.filterNot { it.id == id })

    /** Marks the station as a favorite or not. */
    @Synchronized
    fun setFavorite(id: String, favorite: Boolean) =
        save(_stations.value.map { if (it.id == id) it.copy(favorite = favorite) else it })

    /** Saves the station when it is not saved yet and makes it a favorite. */
    @Synchronized
    fun addFavorite(station: ParsedStation) {
        add(listOf(station))
        _stations.value.firstOrNull { it.url == station.url }?.let { setFavorite(it.id, true) }
    }

    private fun save(stations: List<RadioStation>) {
        val array = JSONArray()
        stations.forEach {
            array.put(
                JSONObject().put("id", it.id).put("name", it.name).put("url", it.url).put("favicon", it.favicon)
                    .put("favorite", it.favorite),
            )
        }
        store.edit { putString(KEY, array.toString()) }
        _stations.value = stations
    }

    private fun read(): List<RadioStation> {
        val text = store.getString(KEY, null) ?: return emptyList()
        return try {
            val array = JSONArray(text)
            (0 until array.length()).map {
                val item = array.getJSONObject(it)
                RadioStation(
                    item.getString("id"), item.getString("name"), item.getString("url"),
                    item.optString("favicon").takeIf { icon -> icon.isNotEmpty() && icon != "null" },
                    item.optBoolean("favorite", false),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private companion object {
        const val KEY = "stations"
    }
}
