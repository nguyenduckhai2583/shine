package com.example.shine.core.data.testdoubles

import com.example.shine.core.data.sync.ChannelSyncScheduler

class FakeChannelSyncScheduler : ChannelSyncScheduler {

    var isImmediateSyncScheduled: Boolean = false
        private set

    var isDailySyncScheduled: Boolean = false
        private set

    var isSyncCancelled: Boolean = false
        private set

    override fun scheduleImmediateSync() {
        isImmediateSyncScheduled = true
    }

    override fun scheduleDailySync(targetHour: Int, targetMinute: Int) {
        isDailySyncScheduled = true
    }

    override fun cancelSync() {
        isSyncCancelled = true
    }
}
