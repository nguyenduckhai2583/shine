package com.example.shine.feature.profile.navigation

import android.content.Intent
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.deeplink.withBackStack
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ProfileShortcutMatcherTest {

    private val handler = AppDeepLinkHandler(
        matchers = setOf(
            ProfileShortcutMatcher().withBackStack { matchResult ->
                listOf<NavKey>(HomeNavKey, matchResult.key)
            },
        ),
    )

    @Test
    fun profileShortcutAction_whenMatched_returnsHomeAndProfile() {
        val intent = Intent().apply {
            putExtra(AppShortcutManager.EXTRA_SHORTCUT_ACTION, AppShortcutManager.ACTION_OPEN_PROFILE)
        }

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ProfileNavKey)),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun unrelatedShortcutAction_whenMatched_returnsNull() {
        val intent = Intent().apply {
            putExtra(AppShortcutManager.EXTRA_SHORTCUT_ACTION, "other")
        }

        assertNull(handler.handleIntent(intent))
    }
}
