package com.example.shine.core.testing.util

import com.example.shine.core.remoteconfig.RemoteConfigClient
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

class FakeRemoteConfigClient : RemoteConfigClient {

    var configuredDefaults: Map<String, Any>? = null
        private set

    var configuredFetchIntervalSeconds: Long? = null
        private set

    var fetchAndActivateCalls: Int = 0
        private set

    var activateCalls: Int = 0
        private set

    var throwOnFetch: Throwable? = null

    private val longValues = mutableMapOf<String, Long>()
    private val booleanValues = mutableMapOf<String, Boolean>()
    private val realTimeUpdates = MutableSharedFlow<Set<String>>(extraBufferCapacity = 1)

    fun setLong(key: String, value: Long) {
        longValues[key] = value
    }

    fun setBoolean(key: String, value: Boolean) {
        booleanValues[key] = value
    }

    suspend fun emitRealTimeUpdate(updatedKeys: Set<String>) {
        realTimeUpdates.emit(updatedKeys)
    }

    override suspend fun configure(defaults: Map<String, Any>, minimumFetchIntervalSeconds: Long) {
        configuredDefaults = defaults
        configuredFetchIntervalSeconds = minimumFetchIntervalSeconds
        defaults.forEach { (key, value) ->
            when (value) {
                is Long -> longValues.putIfAbsent(key, value)
                is Boolean -> booleanValues.putIfAbsent(key, value)
            }
        }
    }

    override suspend fun fetchAndActivate(): Boolean {
        fetchAndActivateCalls++
        throwOnFetch?.let { throw it }
        return true
    }

    override suspend fun activate(): Boolean {
        activateCalls++
        return true
    }

    override fun getLong(key: String): Long = longValues[key] ?: 0L

    override fun getBoolean(key: String): Boolean = booleanValues[key] ?: false

    override fun observeRealTimeUpdates(): Flow<Set<String>> = realTimeUpdates
}
