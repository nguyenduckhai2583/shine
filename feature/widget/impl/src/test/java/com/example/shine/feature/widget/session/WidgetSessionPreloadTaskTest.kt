package com.example.shine.feature.widget.session

import com.example.shine.feature.widget.FakeWidgetRefreshScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSessionPreloadTaskTest {

    private val widgetRefreshScheduler = FakeWidgetRefreshScheduler()
    private val task = WidgetSessionPreloadTask(widgetRefreshScheduler)

    @Test
    fun awaitCompletion_isFalse() {
        assertFalse(task.awaitCompletion)
    }

    @Test
    fun workspacePreload_schedulesWidgetRefreshIfActive() = runTest {
        task.preload("ws-1")

        assertTrue(widgetRefreshScheduler.isScheduledIfActiveCalled)
    }
}
