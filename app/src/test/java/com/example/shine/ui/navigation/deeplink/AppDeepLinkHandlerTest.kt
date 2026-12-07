package com.example.shine.ui.navigation.deeplink

import android.content.Intent
import android.os.Bundle
import com.example.shine.alarm.AlarmConstants
import com.example.shine.core.navigation.deeplink.AppDeepLinkHandler
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.navigation.deeplink.DeepLinkResult
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.core.testing.rules.MockUriRule
import com.example.shine.feature.alarm.api.AlarmListNavKey
import com.example.shine.feature.alarm.navigation.AlarmNavigationModule
import com.example.shine.feature.channel.api.ChannelDetailNavKey
import com.example.shine.feature.channel.navigation.ChannelNavigationModule
import com.example.shine.feature.dm.api.DirectMessageDetailNavKey
import com.example.shine.feature.dm.navigation.DmNavigationModule
import com.example.shine.feature.home.api.HomeNavKey
import com.example.shine.feature.profile.api.ProfileNavKey
import com.example.shine.feature.profile.navigation.ProfileNavigationModule
import com.example.shine.feature.share.api.ShareNavKey
import com.example.shine.feature.share.navigation.ShareNavigationModule
import android.net.Uri
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class AppDeepLinkHandlerTest {

    @get:Rule
    val mockUriRule = MockUriRule()

    private val testHost = "employer.dev.hodfords.uk"
    private lateinit var handler: AppDeepLinkHandler

    @Before
    fun setUp() {
        val config = DeepLinkConfig(host = testHost)
        val matchers = setOf(
            ChannelNavigationModule.provideChannelDeepLinkMatcher(config),
            ChannelNavigationModule.provideChannelWithMessageDeepLinkMatcher(config),
            ChannelNavigationModule.provideChannelShortcutMatcher(),
            DmNavigationModule.provideDmDeepLinkMatcher(config),
            DmNavigationModule.provideDmWithMessageDeepLinkMatcher(config),
            ProfileNavigationModule.provideProfileShortcutMatcher(),
            AlarmNavigationModule.provideAlarmDeepLinkMatcher(),
            ShareNavigationModule.provideShareMatcher(),
        )
        handler = AppDeepLinkHandler(matchers = matchers)
    }

    private fun createViewIntent(url: String?): Intent = mockUriRule.createViewIntent(url)

    @Test
    fun handleIntent_validChannelDeepLinkOnBareHost_returnsSyntheticBackStack() {
        val url = "https://$testHost/chat/channels/general-123"
        val intent = createViewIntent(url)
        val result = handler.handleIntent(intent)

        assertNotNull(result)
        assertEquals(DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("general-123"))), result)
    }

    @Test
    fun handleIntent_validChannelDeepLinkWithSubdomain_returnsSyntheticBackStack() {
        val url = "https://diginex.$testHost/chat/channels/team-dev"
        val intent = createViewIntent(url)
        val result = handler.handleIntent(intent)

        assertNotNull(result)
        assertEquals(DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("team-dev"))), result)
    }

    @Test
    fun handleIntent_validChannelDeepLinkWithMessageId_returnsSyntheticBackStack() {
        val url = "https://diginex.$testHost/chat/channels/team-dev/msg-999"
        val intent = createViewIntent(url)
        val result = handler.handleIntent(intent)

        assertNotNull(result)
        assertEquals(DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("team-dev"))), result)
    }

    @Test
    fun handleIntent_validDmDeepLink_returnsSyntheticBackStack() {
        val url = "https://$testHost/chat/direct-messages/dm-456"
        val intent = createViewIntent(url)
        val result = handler.handleIntent(intent)

        assertNotNull(result)
        assertEquals(DeepLinkResult.Replace(listOf(HomeNavKey, DirectMessageDetailNavKey("dm-456"))), result)
    }

    @Test
    fun handleIntent_profileShortcut_returnsSyntheticBackStack() {
        val intent = mock(Intent::class.java)
        val bundle = mock(Bundle::class.java)
        `when`(bundle.getString(AppShortcutManager.EXTRA_SHORTCUT_ACTION))
            .thenReturn(AppShortcutManager.ACTION_OPEN_PROFILE)
        `when`(intent.extras).thenReturn(bundle)

        val result = handler.handleIntent(intent)

        assertNotNull(result)
        assertEquals(DeepLinkResult.Replace(listOf(HomeNavKey, ProfileNavKey)), result)
    }

    @Test
    fun handleIntent_recentChannelShortcut_returnsSyntheticBackStack() {
        val intent = mock(Intent::class.java)
        val bundle = mock(Bundle::class.java)
        `when`(bundle.getString(AppShortcutManager.EXTRA_CHANNEL_ID)).thenReturn("channel-123")
        `when`(intent.extras).thenReturn(bundle)

        val result = handler.handleIntent(intent)

        assertNotNull(result)
        assertEquals(DeepLinkResult.Replace(listOf(HomeNavKey, ChannelDetailNavKey("channel-123"))), result)
    }

    @Test
    fun handleIntent_openAlarmsUri_returnsSyntheticBackStack() {
        val intent = createViewIntent(AlarmConstants.OPEN_ALARMS_URI)

        val result = handler.handleIntent(intent)

        assertNotNull(result)
        assertEquals(DeepLinkResult.Replace(listOf(HomeNavKey, AlarmListNavKey)), result)
    }

    @Test
    fun handleIntent_alarmDataUriUsedByRingingComponents_returnsNull() {
        assertNull(handler.handleIntent(createViewIntent("shine://alarm/alarm-1")))
        assertNull(handler.handleIntent(createViewIntent("${AlarmConstants.OPEN_ALARMS_URI}/alarm-1")))
    }

    @Test
    fun handleIntent_customSchemeOrHttp_returnsNull() {
        assertNull(handler.handleIntent(createViewIntent("shine://channel/123")))
        assertNull(handler.handleIntent(createViewIntent("http://$testHost/chat/channels/123")))
    }

    @Test
    fun handleIntent_foreignHost_returnsNull() {
        assertNull(handler.handleIntent(createViewIntent("https://random-site.com/chat/channels/123")))
    }

    @Test
    fun handleIntent_unsupportedPath_returnsNull() {
        assertNull(handler.handleIntent(createViewIntent("https://$testHost/chat/random/123")))
        assertNull(handler.handleIntent(createViewIntent("https://$testHost/unknown")))
    }

    @Test
    fun handleIntent_nullIntent_returnsNull() {
        assertNull(handler.handleIntent(null))
    }

    @Suppress("DEPRECATION")
    @Test
    fun handleIntent_shareSingleImage_returnsPushShareKey() {
        val uriString = "content://media/external/images/42"
        val mockUri = mockUriRule.createMockUri(uriString)
        val bundle = mock(Bundle::class.java).apply {
            `when`(getParcelable<Uri>(Intent.EXTRA_STREAM)).thenReturn(mockUri)
        }
        val intent = mock(Intent::class.java).apply {
            `when`(action).thenReturn(Intent.ACTION_SEND)
            `when`(type).thenReturn("image/jpeg")
            `when`(extras).thenReturn(bundle)
        }

        val result = handler.handleIntent(intent)

        assertEquals(
            DeepLinkResult.Push(listOf(ShareNavKey(listOf(uriString)))),
            result,
        )
    }

    @Suppress("DEPRECATION")
    @Test
    fun handleIntent_shareMultipleImages_returnsPushShareKey() {
        val uri1 = "content://media/external/images/1"
        val uri2 = "content://media/external/images/2"
        val mockUris = arrayListOf(
            mockUriRule.createMockUri(uri1),
            mockUriRule.createMockUri(uri2),
        )
        val bundle = mock(Bundle::class.java).apply {
            `when`(getParcelableArrayList<Uri>(Intent.EXTRA_STREAM)).thenReturn(mockUris)
        }
        val intent = mock(Intent::class.java).apply {
            `when`(action).thenReturn(Intent.ACTION_SEND_MULTIPLE)
            `when`(type).thenReturn("image/*")
            `when`(extras).thenReturn(bundle)
        }

        val result = handler.handleIntent(intent)

        assertEquals(
            DeepLinkResult.Push(listOf(ShareNavKey(listOf(uri1, uri2)))),
            result,
        )
    }

    @Suppress("DEPRECATION")
    @Test
    fun handleIntent_shareImageLaunchedFromHistory_returnsNull() {
        val mockUri = mockUriRule.createMockUri("content://media/external/images/99")
        val bundle = mock(Bundle::class.java).apply {
            `when`(getParcelable<Uri>(Intent.EXTRA_STREAM)).thenReturn(mockUri)
        }
        val intent = mock(Intent::class.java).apply {
            `when`(flags).thenReturn(Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY)
            `when`(action).thenReturn(Intent.ACTION_SEND)
            `when`(type).thenReturn("image/png")
            `when`(extras).thenReturn(bundle)
        }

        assertNull(handler.handleIntent(intent))
    }
}
