package com.example.shine.feature.profile.navigation

import android.content.Intent
import android.os.Bundle
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class ProfileShortcutMatcherTest {

    private val handler = AppDeepLinkHandler(
        matchers = setOf(ProfileNavigationModule.provideProfileShortcutMatcher()),
    )

    @Test
    fun handleIntent_profileShortcutAction_returnsHomeAndProfile() {
        val bundle = mock(Bundle::class.java)
        `when`(bundle.getString(AppShortcutManager.EXTRA_SHORTCUT_ACTION))
            .thenReturn(AppShortcutManager.ACTION_OPEN_PROFILE)
        val intent = mock(Intent::class.java)
        `when`(intent.extras).thenReturn(bundle)

        assertEquals(
            DeepLinkResult.Replace(listOf(HomeNavKey, ProfileNavKey)),
            handler.handleIntent(intent),
        )
    }

    @Test
    fun handleIntent_unrelatedAction_returnsNull() {
        val bundle = mock(Bundle::class.java)
        `when`(bundle.getString(AppShortcutManager.EXTRA_SHORTCUT_ACTION)).thenReturn("other")
        val intent = mock(Intent::class.java)
        `when`(intent.extras).thenReturn(bundle)

        assertNull(handler.handleIntent(intent))
    }
}
