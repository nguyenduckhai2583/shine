package com.example.shine.feature.widget.session

import com.example.shine.feature.widget.FakeWidgetRefreshScheduler
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSessionCleanupTaskTest {

    private val widgetRefreshScheduler = FakeWidgetRefreshScheduler()
    private val task = WidgetSessionCleanupTask(widgetRefreshScheduler)

    @Test
    fun cleanUp_cancelsWidgetRefresh() = runTest {
        task.cleanUp()

        assertTrue(widgetRefreshScheduler.isCancelled)
    }
}
