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
package de.entenmusic.ai

/**
 * The texts the language model gets and what is made of its answers. The model only words things:
 * it turns a wish into search terms and writes a short reply. Which songs come out is decided by
 * the [Recommender], the model's text never names a song to play.
 */
object EntePrompts {

    const val MAX_WISH_CHARS = 200
    private const val MAX_QUERIES = 3
    private const val MAX_QUERY_CHARS = 60
    private const val MAX_REPLY_CHARS = 400
    private const val REPLY_TRACKS = 3

    /** Asks for search terms only, in one line. */
    fun wishPrompt(wish: String): String =
        "Du bist die Ente, eine Musik-Assistentin. Der Nutzer wünscht sich Musik. " +
                "Antworte NUR mit 1 bis 3 kurzen Suchbegriffen für YouTube Music, durch Semikolon getrennt. " +
                "Keine Erklärung, keine Anführungszeichen, keine Nummerierung.\n" +
                "Wunsch: ${clean(wish)}"

    /** Asks for two short sentences in the Ente's voice about what was found. */
    fun replyPrompt(wish: String, tracks: List<Track>): String =
        "Du bist die Ente, eine freundliche Musik-Assistentin. Schreibe auf Deutsch höchstens zwei kurze " +
                "Sätze, die dem Nutzer sagen, was du für seinen Wunsch gefunden hast. Erfinde keine Songs, " +
                "nenne nur diese:\n" +
                tracks.take(REPLY_TRACKS).joinToString("\n") { "- ${clean(it.title)} von ${clean(it.artists.joinToString(", "))}" } +
                "\nWunsch: ${clean(wish)}"

    /** Search terms out of the model's answer: the first line, split at `;`, trimmed of marks. */
    fun queries(modelText: String?): List<String> {
        val line = modelText.orEmpty().lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() } ?: return emptyList()
        return line.split(';', '\n')
            .map { it.trim().trim('"', '\'', '„', '“', '*', '-', '•').replace(Regex("^\\d+[.)]\\s*"), "").trim() }
            .filter { it.length in 2..MAX_QUERY_CHARS }
            .distinct()
            .take(MAX_QUERIES)
    }

    /** The model's reply cleaned for the screen, `null` when there is nothing to show. */
    fun reply(modelText: String?): String? =
        modelText?.replace("*", "")?.replace("#", "")?.trim()?.takeIf { it.isNotEmpty() }?.take(MAX_REPLY_CHARS)

    /** The reply without a model, from the result only. */
    fun fallbackReply(wish: String, tracks: List<Track>): String {
        if (tracks.isEmpty()) return "Quak! Zu „${clean(wish)}“ habe ich nichts Passendes gefunden."
        val first = tracks.first()
        return "Quak! Zu „${clean(wish)}“ habe ich ${tracks.size} Songs gefunden, zum Beispiel " +
                "${first.title} von ${first.artists.joinToString(", ")}."
    }

    /** One line, no control characters, short: a song title can hold anything. */
    private fun clean(text: String): String =
        text.map { if (it.isISOControl()) ' ' else it }.joinToString("").replace(Regex("\\s+"), " ").trim().take(MAX_WISH_CHARS)
}
