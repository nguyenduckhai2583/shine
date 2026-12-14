package com.example.shine.feature.widget.session

import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.feature.widget.WidgetRefreshScheduler
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WidgetSessionPreloadTask @Inject constructor(
    private val widgetRefreshScheduler: WidgetRefreshScheduler,
) : SessionPreloadTask {

    override val awaitCompletion: Boolean = false

    override suspend fun preload(workspaceId: String) {
        widgetRefreshScheduler.scheduleIfActive()
    }
}
