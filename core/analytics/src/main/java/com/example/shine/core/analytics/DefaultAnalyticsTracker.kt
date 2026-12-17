package com.example.shine.core.analytics

import android.os.Bundle
import com.google.firebase.analytics.FirebaseAnalytics
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DefaultAnalyticsTracker @Inject constructor(
    private val analytics: FirebaseAnalytics,
) : AnalyticsTracker {

    override fun setUserId(userId: String?) {
        analytics.setUserId(userId)
    }

    override fun logEvent(name: String, params: Map<String, String>) {
        val bundle = if (params.isEmpty()) {
            null
        } else {
            Bundle().apply {
                params.forEach { (key, value) -> putString(key, value) }
            }
        }
        analytics.logEvent(name, bundle)
    }
}
