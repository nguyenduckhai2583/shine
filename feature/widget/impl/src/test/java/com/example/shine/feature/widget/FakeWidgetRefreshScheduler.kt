package com.example.shine.feature.widget

class FakeWidgetRefreshScheduler : WidgetRefreshScheduler {

    var isScheduled: Boolean = false
        private set

    var isScheduledIfActiveCalled: Boolean = false
        private set

    var isImmediateRefreshEnqueued: Boolean = false
        private set

    var isCancelled: Boolean = false
        private set

    override fun schedule() {
        isScheduled = true
    }

    override suspend fun scheduleIfActive() {
        isScheduledIfActiveCalled = true
    }

    override fun enqueueImmediateRefresh() {
        isImmediateRefreshEnqueued = true
    }

    override fun cancel() {
        isCancelled = true
    }
}
