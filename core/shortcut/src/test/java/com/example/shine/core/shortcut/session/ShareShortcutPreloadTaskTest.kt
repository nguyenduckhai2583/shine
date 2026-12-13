package com.example.shine.core.shortcut.session

import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.DirectMessage
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.core.shortcut.FakeShortcutDelegate
import com.example.shine.core.shortcut.ShareShortcutTarget
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.util.FakeAppShortcutManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ShareShortcutPreloadTaskTest {

    private val shortcutDelegate = FakeShortcutDelegate(
        channels = listOf(
            testChannel(id = "ch-1", name = "general", lastActivityAt = 300L),
            testChannel(id = "ch-2", name = "random", lastActivityAt = 100L),
            testChannel(id = "ch-3", name = "alpha", lastActivityAt = 200L),
        ),
        directMessages = listOf(
            DirectMessage(id = "dm-1", name = "Alice", type = ConversationType.DIRECT, lastActivityAt = 500L),
            DirectMessage(id = "dm-2", name = "Design Sync", type = ConversationType.GROUP, lastActivityAt = 200L),
        ),
    )
    private val shortcutManager = FakeAppShortcutManager()
    private val task = ShareShortcutPreloadTask(
        shortcutDelegate = shortcutDelegate,
        shortcutManager = shortcutManager,
    )

    @Test
    fun awaitCompletion_isFalse() {
        assertFalse(task.awaitCompletion)
    }

    @Test
    fun workspacePreload_mergesRecentTargetsSortedByRecency_andCapsAtFour() = runTest {
        task.preload("ws-1")

        assertEquals("ws-1", shortcutDelegate.lastChannelsWorkspaceId)
        assertEquals(AppShortcutManager.MAX_SHARE_SHORTCUTS, shortcutDelegate.lastChannelsLimit)
        assertEquals(AppShortcutManager.MAX_SHARE_SHORTCUTS, shortcutDelegate.lastDirectMessagesLimit)
        assertEquals(1, shortcutManager.updateShareCalls)
        assertEquals(
            listOf(
                ShareShortcutTarget(id = "dm-1", name = "Alice", type = ConversationType.DIRECT),
                ShareShortcutTarget(id = "ch-1", name = "general", type = ConversationType.CHANNEL),
                ShareShortcutTarget(id = "ch-3", name = "alpha", type = ConversationType.CHANNEL),
                ShareShortcutTarget(id = "dm-2", name = "Design Sync", type = ConversationType.GROUP),
            ),
            shortcutManager.lastShareTargets,
        )
    }
}
