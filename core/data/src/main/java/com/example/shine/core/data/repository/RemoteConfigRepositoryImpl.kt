package com.example.shine.core.data.repository

import com.example.shine.core.analytics.CrashReporter
import com.example.shine.core.model.AppRemoteConfig
import com.example.shine.core.remoteconfig.RemoteConfigClient
import com.example.shine.core.remoteconfig.RemoteConfigConstants
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.mapNotNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RemoteConfigRepositoryImpl @Inject constructor(
    private val remoteConfigClient: RemoteConfigClient,
    private val crashReporter: CrashReporter,
) : RemoteConfigRepository {

    private val _config = MutableStateFlow(AppRemoteConfig())
    override val config: StateFlow<AppRemoteConfig> = _config.asStateFlow()

    override suspend fun sync(isDebug: Boolean) {
        val fetchIntervalSeconds = if (isDebug) {
            RemoteConfigConstants.DEBUG_FETCH_INTERVAL_SECONDS
        } else {
            RemoteConfigConstants.PROD_FETCH_INTERVAL_SECONDS
        }
        var isConfigured = false
        try {
            remoteConfigClient.configure(
                defaults = DEFAULT_VALUES,
                minimumFetchIntervalSeconds = fetchIntervalSeconds,
            )
            isConfigured = true
            remoteConfigClient.fetchAndActivate()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            crashReporter.recordException(e)
        } finally {
            if (isConfigured) {
                _config.value = readCurrentConfig()
            }
        }
    }

    override fun observeRealTimeUpdates(): Flow<AppRemoteConfig> {
        return remoteConfigClient.observeRealTimeUpdates()
            .mapNotNull {
                try {
                    remoteConfigClient.activate()
                    val updated = readCurrentConfig()
                    _config.value = updated
                    updated
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    crashReporter.recordException(e)
                    null
                }
            }
    }

    private fun readCurrentConfig(): AppRemoteConfig {
        return AppRemoteConfig(
            minVersionCode = remoteConfigClient.getLong(RemoteConfigConstants.KEY_MIN_VERSION_CODE),
            isMapFeatureEnabled = remoteConfigClient.getBoolean(RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE),
        )
    }

    companion object {
        val DEFAULT_VALUES: Map<String, Any> = mapOf(
            RemoteConfigConstants.KEY_MIN_VERSION_CODE to AppRemoteConfig.DEFAULT_MIN_VERSION_CODE,
            RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE to AppRemoteConfig.DEFAULT_MAP_FEATURE_ENABLED,
        )
    }
}
