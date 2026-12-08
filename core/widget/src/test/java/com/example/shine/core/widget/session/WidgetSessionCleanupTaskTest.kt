package com.example.shine.core.widget.session

import com.example.shine.core.widget.WidgetRefreshScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

class WidgetSessionCleanupTaskTest {

    private val widgetRefreshScheduler: WidgetRefreshScheduler = mock(WidgetRefreshScheduler::class.java)
    private val task = WidgetSessionCleanupTask(widgetRefreshScheduler)

    @Test
    fun cleanUp_cancelsWidgetRefresh() = runTest {
        task.cleanUp()

        verify(widgetRefreshScheduler).cancel()
    }
}
