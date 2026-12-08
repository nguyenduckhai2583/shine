package com.example.shine.core.data.session

import com.example.shine.core.data.testdoubles.FakeChannelSyncScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChannelSyncSessionPreloadTaskTest {

    private val channelSyncScheduler = FakeChannelSyncScheduler()
    private val task = ChannelSyncSessionPreloadTask(channelSyncScheduler)

    @Test
    fun awaitCompletion_isFalse() {
        assertFalse(task.awaitCompletion)
    }

    @Test
    fun workspacePreload_schedulesDailyChannelSync() = runTest {
        task.preload("ws-1")

        assertTrue(channelSyncScheduler.isDailySyncScheduled)
    }
}
