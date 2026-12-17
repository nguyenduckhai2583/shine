package com.example.shine.core.analytics

/**
 * Abstraction for product analytics events and user attribution across feature and data modules
 * without coupling modules directly to the Firebase Analytics SDK.
 */
interface AnalyticsTracker {
    fun setUserId(userId: String?)
    fun logEvent(name: String, params: Map<String, String> = emptyMap())
}
