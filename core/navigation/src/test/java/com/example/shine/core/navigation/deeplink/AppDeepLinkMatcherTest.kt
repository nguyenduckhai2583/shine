package com.example.shine.core.navigation.deeplink

import android.content.Intent
import android.net.Uri
import androidx.navigation3.runtime.NavKey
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
class AppDeepLinkMatcherTest {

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
        val result = handler.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://$baseHost/items/42")))
        assertEquals(DeepLinkResult.Replace(listOf(TestHome, TestItem("42"))), result)
    }

    @Test
    fun handleIntent_wildcardSubdomain_matches() {
        val handler = createHandler()
        val result = handler.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://tenant.$baseHost/items/42")))
        assertEquals(DeepLinkResult.Replace(listOf(TestHome, TestItem("42"))), result)
    }

    @Test
    fun handleIntent_trailingSlash_matches() {
        val handler = createHandler()
        val result = handler.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://$baseHost/items/42/")))
        assertEquals(DeepLinkResult.Replace(listOf(TestHome, TestItem("42"))), result)
    }

    @Test
    fun handleIntent_foreignHost_returnsNull() {
        val handler = createHandler()
        assertNull(handler.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("https://evil.com/items/42"))))
    }

    @Test
    fun handleIntent_httpScheme_returnsNull() {
        val handler = createHandler()
        assertNull(handler.handleIntent(Intent(Intent.ACTION_VIEW, Uri.parse("http://$baseHost/items/42"))))
    }

    @Test
    fun handleIntent_nullIntent_returnsNull() {
        val handler = createHandler()
        assertNull(handler.handleIntent(null))
    }
}
