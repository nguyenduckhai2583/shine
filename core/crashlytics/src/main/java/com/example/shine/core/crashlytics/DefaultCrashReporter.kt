package com.example.shine.core.crashlytics

import com.google.firebase.Firebase
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.crashlytics
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DefaultCrashReporter internal constructor(
    private val crashlyticsProvider: () -> FirebaseCrashlytics,
) : CrashReporter {

    @Inject
    constructor() : this({ Firebase.crashlytics })

    private val crashlytics: FirebaseCrashlytics
        get() = crashlyticsProvider()

    override fun setUserId(userId: String?) {
        crashlytics.setUserId(userId.orEmpty())
    }

    override fun setCustomKey(key: String, value: String) {
        crashlytics.setCustomKey(key, value)
    }

    override fun setCustomKey(key: String, value: Boolean) {
        crashlytics.setCustomKey(key, value)
    }

    override fun log(message: String) {
        crashlytics.log(message)
    }

    override fun recordException(throwable: Throwable) {
        crashlytics.recordException(throwable)
    }
}
