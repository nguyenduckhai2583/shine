package com.example.shine.core.navigation.deeplink

import android.content.ClipData
import android.content.Intent
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkMatcher
import androidx.navigation3.runtime.deeplink.DeepLinkRequest
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.core.testing.rules.MockUriRule
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class AppDeepLinkHandlerUnitTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    @Serializable
    private data object TestHome : AuthenticatedNavKey

    @Serializable
    private data class TestDeepLinkDest(val id: String) : AuthenticatedNavKey

    @Serializable
    private data class TestClipDest(val uri: String) : AuthenticatedNavKey

    private val baseHost = "employer.dev.hodfords.uk"

    @Test
    fun handleIntent_launchedFromHistory_returnsNullEvenWhenMatcherMatches() {
        val uriMatcher = AppDeepLinkMatcher(
            baseHost = baseHost,
            uriPattern = DeepLinkUri("https://$baseHost/items/{id}"),
            serializer = TestDeepLinkDest.serializer(),
        ).withBackStack<TestDeepLinkDest, NavKey> { result ->
            listOf(TestHome, result.key)
        }
        val handler = AppDeepLinkHandler(matchers = setOf(uriMatcher))
        val intent = mockUriRule.createViewIntent("https://$baseHost/items/42").apply {
            `when`(flags).thenReturn(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        }

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun handleIntent_backStackMatcher_returnsReplaceResult() {
        val uriMatcher = AppDeepLinkMatcher(
            baseHost = baseHost,
            uriPattern = DeepLinkUri("https://$baseHost/items/{id}"),
            serializer = TestDeepLinkDest.serializer(),
        ).withBackStack<TestDeepLinkDest, NavKey> { result ->
            listOf(TestHome, result.key)
        }
        val handler = AppDeepLinkHandler(matchers = setOf(uriMatcher))
        val intent = mockUriRule.createViewIntent("https://$baseHost/items/42")

        assertEquals(
            DeepLinkResult.Replace(listOf(TestHome, TestDeepLinkDest("42"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_plainMatcher_forwardsClipDataAndReturnsPushResult() {
        val clipMatcher = object :
            DeepLinkMatcher<TestClipDest, DeepLinkMatcher.MatchResult<TestClipDest>>() {
            override fun matchRequest(request: DeepLinkRequest): MatchResult<TestClipDest>? {
                val clipData = request.extras[ClipDataExtrasKey] ?: return null
                val uri = clipData.getItemAt(0)?.uri?.toString() ?: return null
                return MatchResult(TestClipDest(uri))
            }
        }

        val uriString = "content://media/external/images/7"
        val mockUri = mockUriRule.createMockUri(uriString)
        val clipItem = mock(ClipData.Item::class.java).apply {
            `when`(uri).thenReturn(mockUri)
        }
        val clipData = mock(ClipData::class.java).apply {
            `when`(itemCount).thenReturn(1)
            `when`(getItemAt(0)).thenReturn(clipItem)
        }
        val intent = mock(Intent::class.java).apply {
            `when`(this.clipData).thenReturn(clipData)
        }

        val handler = AppDeepLinkHandler(matchers = setOf(clipMatcher))

        assertEquals(
            DeepLinkResult.Push(listOf(TestClipDest(uriString))),
            handler.handleIntent(intent),
        )
    }
}
