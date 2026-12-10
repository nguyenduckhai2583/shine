package com.example.shine.core.data.testdoubles

import com.example.shine.core.data.sync.FcmTokenSyncScheduler

class FakeFcmTokenSyncScheduler : FcmTokenSyncScheduler {

    val scheduledTokens = mutableListOf<String?>()

    var isSyncCancelled: Boolean = false
        private set

    override fun scheduleTokenSync(token: String?) {
        scheduledTokens += token
    }

    override fun cancelSync() {
        isSyncCancelled = true
    }
}
