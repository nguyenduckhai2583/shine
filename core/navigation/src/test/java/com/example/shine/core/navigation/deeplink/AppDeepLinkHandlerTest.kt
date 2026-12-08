package com.example.shine.core.navigation.deeplink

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

class AppDeepLinkHandlerTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    @Serializable
    private data object TestHomeKey : AuthenticatedNavKey

    @Serializable
    private data class TestDetailKey(val id: String) : AuthenticatedNavKey

    @Serializable
    private data object TestModalKey : AuthenticatedNavKey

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
        val intent = mockUriRule.createViewIntent("https://$testHost/items/123").apply {
            `when`(flags).thenReturn(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
        }

        assertNull(handler.handleIntent(intent))
    }

    @Test
    fun backStackMatcher_whenMatched_returnsReplaceResult() {
        val handler = AppDeepLinkHandler(matchers = setOf(backStackMatcher()))
        val intent = mockUriRule.createViewIntent("https://diginex.$testHost/items/123/")

        assertEquals(
            DeepLinkResult.Replace(listOf(TestHomeKey, TestDetailKey("123"))),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun plainMatcher_whenMatched_returnsPushResult() {
        val handler = AppDeepLinkHandler(matchers = setOf(pushMatcher()))
        val intent = mockUriRule.createViewIntent("https://$testHost/modal")

        assertEquals(
            DeepLinkResult.Push(listOf(TestModalKey)),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun unmatchedIntent_whenHandled_returnsNull() {
        val handler = AppDeepLinkHandler(matchers = setOf(backStackMatcher(), pushMatcher()))

        assertNull(handler.handleIntent(mockUriRule.createViewIntent("https://other.com/items/123")))
        assertNull(handler.handleIntent(mockUriRule.createViewIntent("http://$testHost/items/123")))
        assertNull(handler.handleIntent(mock(Intent::class.java)))
    }
}
