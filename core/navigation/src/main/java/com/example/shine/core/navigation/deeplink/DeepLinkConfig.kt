package com.example.shine.core.navigation.deeplink

/**
 * Environment-specific deep link configuration provided by `:app` from `BuildConfig`.
 */
data class DeepLinkConfig(
    val host: String,
)

/**
 * Common deep link scheme constants shared across modules.
 */
object InternalDeepLinks {
    const val SCHEME_HTTPS = "https"
    const val SCHEME_SHINE = "shine"
}
