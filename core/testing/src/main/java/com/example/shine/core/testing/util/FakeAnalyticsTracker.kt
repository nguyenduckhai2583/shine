package com.example.shine.core.testing.util

import com.example.shine.core.analytics.AnalyticsTracker

class FakeAnalyticsTracker : AnalyticsTracker {

    var userId: String? = null
        private set

    val loggedEvents: MutableList<Pair<String, Map<String, String>>> = mutableListOf()

    override fun setUserId(userId: String?) {
        this.userId = userId
    }

    override fun logEvent(name: String, params: Map<String, String>) {
        loggedEvents += name to params
    }
}
