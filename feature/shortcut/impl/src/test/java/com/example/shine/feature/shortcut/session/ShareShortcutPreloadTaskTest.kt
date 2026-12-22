package com.example.shine.feature.shortcut.session

import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.DirectMessage
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import com.example.shine.feature.shortcut.api.FakeAppShortcutManager
import com.example.shine.feature.shortcut.api.ShareShortcutTarget
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ShareShortcutPreloadTaskTest {

    private val channelRepository = FakeChannelRepository(
        initialChannels = listOf(
            testChannel(id = "ch-1", name = "general", lastActivityAt = 300L),
            testChannel(id = "ch-2", name = "random", lastActivityAt = 100L),
            testChannel(id = "ch-3", name = "alpha", lastActivityAt = 200L),
        ),
    )
    private val directMessageRepository = FakeDirectMessageRepository(
        initialDms = listOf(
            DirectMessage(id = "dm-1", name = "Alice", type = ConversationType.DIRECT, lastActivityAt = 500L),
            DirectMessage(id = "dm-2", name = "Design Sync", type = ConversationType.GROUP, lastActivityAt = 200L),
        ),
    )
    private val shortcutManager = FakeAppShortcutManager()
    private val task = ShareShortcutPreloadTask(
        channelRepository = channelRepository,
        directMessageRepository = directMessageRepository,
        shortcutManager = shortcutManager,
    )

    @Test
    fun awaitCompletion_isFalse() {
        assertFalse(task.awaitCompletion)
    }

    @Test
    fun workspacePreload_mergesRecentTargetsSortedByRecency_andCapsAtFour() = runTest {
        task.preload("ws-1")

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
