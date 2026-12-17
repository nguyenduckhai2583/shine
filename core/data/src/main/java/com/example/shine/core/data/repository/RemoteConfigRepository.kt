package com.example.shine.core.data.repository

import com.example.shine.core.model.AppRemoteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface RemoteConfigRepository {
    val config: StateFlow<AppRemoteConfig>
    suspend fun sync(isDebug: Boolean)
    fun observeRealTimeUpdates(): Flow<AppRemoteConfig>
}
