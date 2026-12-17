package com.example.shine.remoteconfig

import com.example.shine.BuildConfig
import com.example.shine.core.common.di.ApplicationScope
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.data.repository.RemoteConfigRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Fetches and activates Firebase Remote Config defaults/values on startup and listens for
 * real-time config updates for kill switches and minimum version enforcement.
 */
@Singleton
class RemoteConfigStartupTask @Inject constructor(
    private val remoteConfigRepository: RemoteConfigRepository,
    @ApplicationScope private val scope: CoroutineScope,
) : AppStartupTask {

    private var syncJob: Job? = null

    override fun start() {
        if (syncJob?.isActive == true) return

        syncJob = scope.launch {
            remoteConfigRepository.sync(isDebug = BuildConfig.DEBUG)
            remoteConfigRepository.observeRealTimeUpdates().collect()
        }
    }
}
