package com.example.shine.core.remoteconfig

import kotlinx.coroutines.flow.Flow

/**
 * Abstraction over Firebase Remote Config SDK so data and feature modules remain decoupled
 * from Firebase and easily testable with fakes.
 */
interface RemoteConfigClient {
    suspend fun configure(defaults: Map<String, Any>, minimumFetchIntervalSeconds: Long)
    suspend fun fetchAndActivate(): Boolean
    suspend fun activate(): Boolean
    fun getLong(key: String): Long
    fun getBoolean(key: String): Boolean
    fun observeRealTimeUpdates(): Flow<Set<String>>
}
