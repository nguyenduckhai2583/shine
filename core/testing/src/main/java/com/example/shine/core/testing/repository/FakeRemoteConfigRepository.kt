package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.RemoteConfigRepository
import com.example.shine.core.model.AppRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop

class FakeRemoteConfigRepository(
    initialConfig: AppRemoteConfig = AppRemoteConfig(),
) : RemoteConfigRepository {

    private val _config = MutableStateFlow(initialConfig)
    override val config: StateFlow<AppRemoteConfig> = _config.asStateFlow()

    var syncCalls: Int = 0
        private set

    var lastSyncIsDebug: Boolean? = null
        private set

    fun setConfig(newConfig: AppRemoteConfig) {
        _config.value = newConfig
    }

    override suspend fun sync(isDebug: Boolean) {
        syncCalls++
        lastSyncIsDebug = isDebug
    }

    override fun observeRealTimeUpdates(): Flow<AppRemoteConfig> = _config.drop(1)
}
