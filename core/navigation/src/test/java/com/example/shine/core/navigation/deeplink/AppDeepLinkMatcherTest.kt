package com.example.shine.core.navigation.deeplink

import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.DeepLinkUri
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.core.testing.rules.MockUriRule
import kotlinx.serialization.Serializable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test

class AppDeepLinkMatcherTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    @Serializable
    private data object TestHome : AuthenticatedNavKey

    @Serializable
    private data class TestItem(val itemId: String) : AuthenticatedNavKey

    private val baseHost = "employer.dev.hodfords.uk"

    private fun createHandler(): AppDeepLinkHandler {
        val matcher = AppDeepLinkMatcher(
            baseHost = baseHost,
            uriPattern = DeepLinkUri("https://$baseHost/items/{itemId}"),
            serializer = TestItem.serializer(),
        ).withBackStack<TestItem, NavKey> { result ->
            listOf(TestHome, result.key)
        }
        return AppDeepLinkHandler(matchers = setOf(matcher))
    }

    @Test
    fun handleIntent_bareHost_matches() {
        val handler = createHandler()
        val result = handler.handleIntent(mockUriRule.createViewIntent("https://$baseHost/items/42"))
        assertEquals(DeepLinkResult.Replace(listOf(TestHome, TestItem("42"))), result)
    }

    @Test
    fun handleIntent_wildcardSubdomain_matches() {
        val handler = createHandler()
        val result = handler.handleIntent(mockUriRule.createViewIntent("https://tenant.$baseHost/items/42"))
        assertEquals(DeepLinkResult.Replace(listOf(TestHome, TestItem("42"))), result)
    }

    @Test
    fun handleIntent_trailingSlash_matches() {
        val handler = createHandler()
        val result = handler.handleIntent(mockUriRule.createViewIntent("https://$baseHost/items/42/"))
        assertEquals(DeepLinkResult.Replace(listOf(TestHome, TestItem("42"))), result)
    }

    @Test
    fun handleIntent_foreignHost_returnsNull() {
        val handler = createHandler()
        assertNull(handler.handleIntent(mockUriRule.createViewIntent("https://evil.com/items/42")))
    }

    @Test
    fun handleIntent_httpScheme_returnsNull() {
        val handler = createHandler()
        assertNull(handler.handleIntent(mockUriRule.createViewIntent("http://$baseHost/items/42")))
    }

    @Test
    fun handleIntent_nullIntent_returnsNull() {
        val handler = createHandler()
        assertNull(handler.handleIntent(null))
    }
}
