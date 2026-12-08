package com.example.shine.core.navigation.deeplink

import android.content.ClipData
import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.AuthenticatedNavKey
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AppDeepLinkHandlerTest {

    @Serializable
    private data object TestHomeKey : AuthenticatedNavKey

    @Serializable
    private data class TestDetailKey(val id: String) : AuthenticatedNavKey

    @Serializable
    private data object TestModalKey : AuthenticatedNavKey

    @Serializable
    private data class TestClipKey(val uri: String) : AuthenticatedNavKey

    private val testHost = "employer.dev.hodfords.uk"

    private fun backStackMatcher(): DeepLinkMatcher<NavKey, *> =
        AppDeepLinkMatcher(
            baseHost = testHost,
            uriPattern = DeepLinkUri("https://$testHost/items/{id}"),
            serializer = TestDetailKey.serializer(),
        ).withBackStack { matchResult ->
            listOf<NavKey>(TestHomeKey, matchResult.key)
        }

    private fun pushMatcher(): DeepLinkMatcher<NavKey, *> =
        object : DeepLinkMatcher<TestModalKey, DeepLinkMatcher.MatchResult<TestModalKey>>() {
            override fun matchRequest(request: DeepLinkRequest): MatchResult<TestModalKey>? {
                val uri = request.uri ?: return null
                return if (uri.path == "/modal") MatchResult(TestModalKey) else null
            }
        }

    @Test
    fun nullIntent_whenHandled_returnsNull() {
        val handler = AppDeepLinkHandler(matchers = setOf(backStackMatcher()))

        assertNull(handler.handleIntent(null))
    }

    @Test
    fun intentLaunchedFromHistory_whenHandled_returnsNull() {
        val handler = AppDeepLinkHandler(matchers = setOf(backStackMatcher()))
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://$testHost/items/123")).apply {
            addFlags(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        }

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun backStackMatcher_whenMatched_returnsReplaceResult() {
        val handler = AppDeepLinkHandler(matchers = setOf(backStackMatcher()))
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://diginex.$testHost/items/123/"))

        assertEquals(
            DeepLinkResult.Replace(listOf(TestHomeKey, TestDetailKey("123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun plainMatcher_whenMatched_returnsPushResult() {
        val handler = AppDeepLinkHandler(matchers = setOf(pushMatcher()))
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://$testHost/modal"))

        assertEquals(
            DeepLinkResult.Push(listOf(TestModalKey)),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun plainMatcher_withClipData_forwardsClipDataAndReturnsPushResult() {
        val clipMatcher = object :
            DeepLinkMatcher<TestClipKey, DeepLinkMatcher.MatchResult<TestClipKey>>() {
            override fun matchRequest(request: DeepLinkRequest): MatchResult<TestClipKey>? {
                val clipData = request.extras[ClipDataExtrasKey] ?: return null
                val uri = clipData.getItemAt(0)?.uri?.toString() ?: return null
                return MatchResult(TestClipKey(uri))
            }
        }
        val uriString = "content://media/external/images/7"
        val intent = Intent().apply {
            clipData = ClipData.newRawUri(null, Uri.parse(uriString))
        }
        val handler = AppDeepLinkHandler(matchers = setOf(clipMatcher))

        assertEquals(
            DeepLinkResult.Push(listOf(TestClipKey(uriString))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun unmatchedIntent_whenHandled_returnsNull() {
        val handler = AppDeepLinkHandler(matchers = setOf(backStackMatcher(), pushMatcher()))

        assertNull(handler.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://other.com/items/123"))))
        assertNull(handler.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("http://$testHost/items/123"))))
        assertNull(handler.handleIntent(Intent()))
    }
}
