package com.example.shine.core.common.crash

/**
 * Abstraction for crash and non-fatal error reporting across feature and data modules
 * without coupling modules directly to the Firebase Crashlytics SDK.
 */
interface CrashReporter {
    fun setUserId(userId: String?)
    fun setCustomKey(key: String, value: String)
    fun setCustomKey(key: String, value: Boolean)
    fun log(message: String)
    fun recordException(throwable: Throwable)
}
