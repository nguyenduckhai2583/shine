package com.example.shine.core.navigation.deeplink

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.BackStackMatchResult
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.emptyRequestExtras
import androidx.navigation3.runtime.deeplink.invoke
import androidx.navigation3.runtime.deeplink.requestExtras
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppDeepLinkHandler @Inject constructor(
    private val matchers: Set<@JvmSuppressWildcards DeepLinkMatcher<NavKey, *>>,
) {

    /**
     * Matches an incoming [Intent] against all registered [DeepLinkMatcher]s.
     * Matchers wrapped with `withBackStack` produce [DeepLinkResult.Replace];
     * single-destination matchers produce [DeepLinkResult.Push].
     */
    fun handleIntent(intent: Intent?): DeepLinkResult? {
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

        val result = matchers.firstNotNullOfOrNull { it.match(request) } ?: return null
        return when (result) {
            is BackStackMatchResult<*, *> -> DeepLinkResult.Replace(
                result.backStack.filterIsInstance<NavKey>(),
            )

            else -> DeepLinkResult.Push(listOf(result.key))
        }
    }
}
