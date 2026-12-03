package com.example.shine.core.testing.util

import com.example.shine.core.location.LocationServiceController

class FakeLocationServiceController : LocationServiceController {
    var startCalls: Int = 0
        private set

    var stopCalls: Int = 0
        private set

    var isRunning: Boolean = false
        private set

    override fun start() {
        startCalls++
        isRunning = true
    }

    override fun stop() {
        stopCalls++
        isRunning = false
    }
}
