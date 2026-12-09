package com.example.shine.core.testing.util

import com.example.shine.core.common.crash.CrashReporter

class FakeCrashReporter : CrashReporter {
    var userId: String? = null
        private set

    var customKeys: Map<String, Any> = emptyMap()
        private set

    var logs: List<String> = emptyList()
        private set

    var recordedExceptions: List<Throwable> = emptyList()
        private set

    override fun setUserId(userId: String?) {
        this.userId = userId
    }

    override fun setCustomKey(key: String, value: String) {
        customKeys += key to value
    }

    override fun setCustomKey(key: String, value: Boolean) {
        customKeys += key to value
    }

    override fun log(message: String) {
        logs += message
    }

    override fun recordException(throwable: Throwable) {
        recordedExceptions += throwable
    }
}
