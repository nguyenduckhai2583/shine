package com.example.shine.core.widget

import app.cash.turbine.test
import com.example.shine.core.model.Channel
import com.example.shine.core.testing.data.testChannel
import com.example.shine.core.testing.repository.FakeChannelRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppWidgetDelegateTest {

    private val channels = listOf(
        testChannel(id = "ch-1", name = "general", lastActivityAt = 100L),
        testChannel(id = "ch-2", name = "random", lastActivityAt = 300L),
        testChannel(id = "ch-3", name = "engineering", lastActivityAt = 200L),
        testChannel(id = "ch-4", name = "design", lastActivityAt = 50L),
    )
    private val channelRepository = FakeChannelRepository(channels)
    private val delegate = AppWidgetDelegate(channelRepository)

    @Test
    fun getRecentChannels_delegatesWithLimit() = runTest {
        val recent = delegate.getRecentChannels(workspaceId = "ws-1", limit = 3)

        assertEquals(listOf("ch-2", "ch-3", "ch-1"), recent.map(Channel::id))
    }

    @Test
    fun observeRecentChannels_delegatesWithLimit() = runTest {
        delegate.observeRecentChannels(workspaceId = "ws-1", limit = 2).test {
            assertEquals(listOf("ch-1", "ch-2"), awaitItem().map(Channel::id))
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun refreshChannels_delegatesToRepository() = runTest {
        val result = delegate.refreshChannels(workspaceId = "ws-1")

        assertTrue(result.isSuccess)
        assertEquals(1, channelRepository.getChannelsCallCount)
    }

    @Test
    fun refreshChannels_returnsFailureWhenRepositoryFails() = runTest {
        val expectedError = IllegalStateException("Network failed")
        channelRepository.nextError = expectedError

        val result = delegate.refreshChannels(workspaceId = "ws-1")

        assertTrue(result.isFailure)
        assertEquals(expectedError, result.exceptionOrNull())
        assertEquals(1, channelRepository.getChannelsCallCount)
    }
}
