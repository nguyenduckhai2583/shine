package com.example.shine.core.navigation.deeplink

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.emptyRequestExtras
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.deeplink.requestExtras
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppDeepLinkHandler @Inject constructor(
    private val matchers: Set<@JvmSuppressWildcards BackStackMatcher<*, NavKey>>,
) {

    /**
     * Matches an incoming [Intent] against all registered [BackStackMatcher]s.
     * Handles Web URL Deep Links (via intent.data), App Shortcuts (via intent.extras),
     * and Share Intents (via action, mimeType, extras, and clipData).
     */
    fun handleIntent(intent: Intent?): List<NavKey>? {
        if (intent == null) return null
        if ((intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) != 0) return null

        val extraClipData = intent.clipData?.let { clip ->
            requestExtras { put(ClipDataExtrasKey, clip) }
        } ?: emptyRequestExtras()

        val request = try {
            DeepLinkRequest(intent, extraClipData)
        } catch (_: Exception) {
            null
        } ?: return null

        return matchers.firstNotNullOfOrNull { it.match(request) }?.backStack
    }
}
