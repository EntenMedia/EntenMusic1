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

/**
 * Which addresses the sign-in window may open (Google's sign in moves between several of its own
 * domains, so the list is wide on purpose). It is a browser for signing in to Google and YouTube
 * only: every other address (a link of an ad, a redirect to somewhere else) is not opened in it,
 * and nothing but https is.
 */
internal object SignInPages {

    private val DOMAINS = listOf(
        "youtube.com", "gstatic.com", "googleusercontent.com", "googleapis.com", "ggpht.com", "googlevideo.com",
    )

    /** Google's own addresses in every country: google.com, google.de, google.co.uk ... */
    private val GOOGLE = Regex("""(.+\.)?google\.([a-z]{2,3}\.)?[a-z]{2,3}""")

    /** `true` for https addresses of Google or YouTube and their subdomains. */
    fun allows(scheme: String?, host: String?): Boolean {
        if (scheme != "https" || host == null) return false
        val clean = host.lowercase()
        return GOOGLE.matches(clean) || DOMAINS.any { clean == it || clean.endsWith(".$it") }
    }
}
