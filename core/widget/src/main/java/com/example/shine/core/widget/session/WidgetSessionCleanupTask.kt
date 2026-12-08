package com.example.shine.core.widget.session

import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.core.widget.WidgetRefreshScheduler
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetSessionCleanupTask @Inject constructor(
    private val widgetRefreshScheduler: WidgetRefreshScheduler,
) : SessionCleanupTask {

    override suspend fun cleanUp() {
        widgetRefreshScheduler.cancel()
    }
}
