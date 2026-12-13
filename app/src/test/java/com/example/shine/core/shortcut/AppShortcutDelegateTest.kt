package com.example.shine.core.shortcut

import com.example.shine.core.model.Channel
import com.example.shine.core.model.ConversationType
import com.example.shine.core.model.DirectMessage
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.repository.FakeDirectMessageRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class AppShortcutDelegateTest {

    private val channelRepository = FakeChannelRepository(
        initialChannels = listOf(
            testChannel(id = "ch-1", name = "general", lastActivityAt = 100L),
            testChannel(id = "ch-err", name = "broken", lastActivityAt = 999L, syncStatus = SyncStatus.ERROR),
            testChannel(id = "ch-2", name = "random", lastActivityAt = 300L),
            testChannel(id = "ch-3", name = "alpha", lastActivityAt = 200L),
        ),
    )
    private val directMessageRepository = FakeDirectMessageRepository(
        initialDms = listOf(
            DirectMessage(id = "dm-1", name = "Alice", type = ConversationType.DIRECT, lastActivityAt = 500L),
            DirectMessage(id = "dm-2", name = "Design Sync", type = ConversationType.GROUP, lastActivityAt = 200L),
            DirectMessage(id = "dm-3", name = "Bob", type = ConversationType.DIRECT, lastActivityAt = 100L),
        ),
    )
    private val delegate = AppShortcutDelegate(
        channelRepository = channelRepository,
        directMessageRepository = directMessageRepository,
    )

    @Test
    fun getRecentChannels_delegatesWithLimitAndExcludesErrors() = runTest {
        val recent = delegate.getRecentChannels(workspaceId = "ws-1", limit = 2)

        assertEquals(listOf("ch-2", "ch-3"), recent.map(Channel::id))
    }

    @Test
    fun getRecentDirectMessages_delegatesWithLimit() = runTest {
        val recent = delegate.getRecentDirectMessages(limit = 2)

        assertEquals(listOf("dm-1", "dm-2"), recent.map(DirectMessage::id))
    }
}
