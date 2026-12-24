package com.example.shine.feature.shortcut

import android.app.Application
import android.content.Context
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import com.example.shine.core.model.ConversationType
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.feature.shortcut.api.ShareShortcutTarget
import com.example.shine.feature.shortcut.api.ShortcutConstants
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DefaultAppShortcutManagerTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var context: Context
    private lateinit var shortcutManager: DefaultAppShortcutManager

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        val dispatcher = mainDispatcherRule.testDispatcher
        shortcutManager = DefaultAppShortcutManager(
            context = context,
            deepLinkConfig = DeepLinkConfig(host = "example.com"),
            iconLoader = ShareShortcutIconLoader(
                context = context,
                ioDispatcher = dispatcher,
            ),
            ioDispatcher = dispatcher,
        )
        shortcutManager.removeAllDynamicShortcuts()
    }

    @Test
    fun updateRecentChannelShortcut_pushesDynamicShortcutWithUri() {
        shortcutManager.updateRecentChannelShortcut(channelId = "chan-99", channelName = "general")

        val shortcuts = ShortcutManagerCompat.getDynamicShortcuts(context)
        val recent = shortcuts.single { it.id == ShortcutConstants.SHORTCUT_ID_RECENT_CHANNEL }
        assertEquals("#general", recent.shortLabel.toString())
        assertEquals("https://example.com/chat/channels/chan-99", recent.intent.data.toString())
    }

    @Test
    fun removeRecentChannelShortcut_removesRecentShortcut() {
        shortcutManager.updateRecentChannelShortcut(channelId = "chan-1", channelName = "general")
        shortcutManager.removeRecentChannelShortcut()

        val ids = ShortcutManagerCompat.getDynamicShortcuts(context).map { it.id }
        assertFalse(ShortcutConstants.SHORTCUT_ID_RECENT_CHANNEL in ids)
    }

    @Test
    fun updateShareShortcuts_skipsThreads_capsAtFour_andCreatesExpectedIds() = runTest {
        val targets = listOf(
            ShareShortcutTarget(id = "th-1", name = "Thread", type = ConversationType.THREAD),
            ShareShortcutTarget(id = "ch-1", name = "general", type = ConversationType.CHANNEL),
            ShareShortcutTarget(id = "dm-1", name = "Alice", type = ConversationType.DIRECT),
            ShareShortcutTarget(id = "ch-2", name = "random", type = ConversationType.CHANNEL),
            ShareShortcutTarget(id = "dm-2", name = "Design", type = ConversationType.GROUP),
            ShareShortcutTarget(id = "ch-3", name = "extra", type = ConversationType.CHANNEL),
        )

        shortcutManager.updateShareShortcuts(targets)

        val shortcuts = ShortcutManagerCompat.getDynamicShortcuts(context)
        assertEquals(
            setOf("share_channel_ch-1", "share_dm_dm-1", "share_channel_ch-2", "share_dm_dm-2"),
            shortcuts.asSequence().map { it.id }.toSet(),
        )
        assertTrue(shortcuts.all { ShortcutConstants.SHARE_TARGET_CATEGORY in it.categories.orEmpty() })
    }

    @Test
    @Config(sdk = [29])
    fun removeShareShortcuts_removesOnlyShareShortcuts() = runTest {
        shortcutManager.updateRecentChannelShortcut(channelId = "chan-1", channelName = "general")
        shortcutManager.updateShareShortcuts(
            listOf(
                ShareShortcutTarget(id = "ch-1", name = "general", type = ConversationType.CHANNEL),
                ShareShortcutTarget(id = "dm-1", name = "Alice", type = ConversationType.DIRECT),
            ),
        )

        shortcutManager.removeShareShortcuts()

        val ids = ShortcutManagerCompat.getDynamicShortcuts(context).map { it.id }
        assertEquals(listOf(ShortcutConstants.SHORTCUT_ID_RECENT_CHANNEL), ids)
    }

    @Test
    fun ensureConversationShortcut_pushesLongLivedShortcutAndReturnsIdAndIcon() = runTest {
        val (id, icon) = shortcutManager.ensureConversationShortcut(
            ShareShortcutTarget(id = "dm-42", name = "Bob", type = ConversationType.DIRECT),
        )

        assertEquals("share_dm_dm-42", id)
        assertTrue(icon != null)
        val shortcuts = ShortcutManagerCompat.getShortcuts(
            context,
            ShortcutManagerCompat.FLAG_MATCH_DYNAMIC or ShortcutManagerCompat.FLAG_MATCH_CACHED,
        )
        val shortcut = shortcuts.single { it.id == "share_dm_dm-42" }
        assertEquals("Bob", shortcut.shortLabel.toString())
        assertEquals("https://example.com/chat/direct-messages/dm-42", shortcut.intent.data.toString())
        assertFalse(shortcut.isExcludedFromSurfaces(ShortcutInfoCompat.SURFACE_LAUNCHER))
    }

    @Test
    fun ensureConversationShortcut_preservesExistingShareShortcutRankAndCategory() = runTest {
        shortcutManager.updateShareShortcuts(
            listOf(
                ShareShortcutTarget(id = "ch-1", name = "general", type = ConversationType.CHANNEL),
                ShareShortcutTarget(id = "dm-2", name = "Alice", type = ConversationType.DIRECT),
            ),
        )

        shortcutManager.ensureConversationShortcut(
            ShareShortcutTarget(id = "dm-2", name = "Alice", type = ConversationType.DIRECT),
        )

        val shortcut = ShortcutManagerCompat.getDynamicShortcuts(context).single { it.id == "share_dm_dm-2" }
        assertEquals(2, shortcut.rank)
        assertTrue(ShortcutConstants.SHARE_TARGET_CATEGORY in shortcut.categories.orEmpty())
    }

    @Test
    fun updateShareShortcuts_doesNotRemoveBubbleOnlyConversationShortcut() = runTest {
        shortcutManager.ensureConversationShortcut(
            ShareShortcutTarget(id = "dm-99", name = "Charlie", type = ConversationType.DIRECT),
        )

        shortcutManager.updateShareShortcuts(
            listOf(ShareShortcutTarget(id = "ch-1", name = "general", type = ConversationType.CHANNEL)),
        )

        val ids = ShortcutManagerCompat.getShortcuts(
            context,
            ShortcutManagerCompat.FLAG_MATCH_DYNAMIC or ShortcutManagerCompat.FLAG_MATCH_CACHED,
        ).map { it.id }
        assertTrue("share_dm_dm-99" in ids)
        assertTrue("share_channel_ch-1" in ids)
    }

    @Test
    fun removeAllDynamicShortcuts_clearsAllShortcuts() = runTest {
        shortcutManager.updateRecentChannelShortcut(channelId = "chan-1", channelName = "general")
        shortcutManager.updateShareShortcuts(
            listOf(ShareShortcutTarget(id = "ch-1", name = "general", type = ConversationType.CHANNEL)),
        )

        shortcutManager.removeAllDynamicShortcuts()

        assertTrue(ShortcutManagerCompat.getDynamicShortcuts(context).isEmpty())
    }
}
