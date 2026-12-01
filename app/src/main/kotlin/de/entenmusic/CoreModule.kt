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
package de.entenmusic

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import me.knighthat.kreate3.database.ActiveUser
import org.koin.dsl.bind
import org.koin.dsl.module

/**
 * What the taken over modules expect the app to provide:
 *
 * - the app's long lived [CoroutineScope], for work that must outlive a screen
 * - the [ActiveUser], backed by the active profile, see [ProfileUserSync]
 */
val coreModule = module {
    single { CoroutineScope(SupervisorJob() + Dispatchers.Default) }
    single(createdAtStart = true) { ProfileUserSync(get(), get(), get()) } bind ActiveUser::class
}
