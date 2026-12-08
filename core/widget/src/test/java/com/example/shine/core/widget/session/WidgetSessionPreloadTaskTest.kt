package com.example.shine.core.widget.session

import com.example.shine.core.widget.WidgetRefreshScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

class WidgetSessionPreloadTaskTest {

    private val widgetRefreshScheduler: WidgetRefreshScheduler = mock(WidgetRefreshScheduler::class.java)
    private val task = WidgetSessionPreloadTask(widgetRefreshScheduler)

    @Test
    fun awaitCompletion_isFalse() {
        assertFalse(task.awaitCompletion)
    }

    @Test
    fun preload_schedulesWidgetRefreshIfActive() = runTest {
        task.preload("ws-1")

        verify(widgetRefreshScheduler).scheduleIfActive()
    }
}
