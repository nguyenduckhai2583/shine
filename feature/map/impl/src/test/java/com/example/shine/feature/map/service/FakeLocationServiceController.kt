package com.example.shine.feature.map.service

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
