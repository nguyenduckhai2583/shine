package com.example.shine.core.navigation.deeplink

import androidx.navigation3.runtime.NavKey

sealed interface DeepLinkResult {
    val keys: List<NavKey>

    /** Replaces the entire back stack (Web URL deep links, app shortcuts, alarms). */
    data class Replace(override val keys: List<NavKey>) : DeepLinkResult

    /** Pushes destination(s) on top of the current back stack (share intents). */
    data class Push(override val keys: List<NavKey>) : DeepLinkResult
}
