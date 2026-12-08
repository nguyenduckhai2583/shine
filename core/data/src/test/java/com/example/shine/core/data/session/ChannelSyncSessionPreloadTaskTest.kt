package com.example.shine.core.data.session

import com.example.shine.core.data.sync.ChannelSyncScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

class ChannelSyncSessionPreloadTaskTest {

    private val channelSyncScheduler: ChannelSyncScheduler = mock(ChannelSyncScheduler::class.java)
    private val task = ChannelSyncSessionPreloadTask(channelSyncScheduler)

    @Test
    fun awaitCompletion_isFalse() {
        assertFalse(task.awaitCompletion)
    }

    @Test
    fun preload_schedulesDailyChannelSync() = runTest {
        task.preload("ws-1")

        verify(channelSyncScheduler).scheduleDailySync()
    }
}
