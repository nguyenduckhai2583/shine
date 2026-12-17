package com.example.shine.core.remoteconfig

import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.remoteConfigSettings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class DefaultRemoteConfigClient @Inject constructor(
    private val remoteConfig: FirebaseRemoteConfig,
) : RemoteConfigClient {

    override suspend fun configure(defaults: Map<String, Any>, minimumFetchIntervalSeconds: Long) {
        val settings = remoteConfigSettings {
            this.minimumFetchIntervalInSeconds = minimumFetchIntervalSeconds
        }
        remoteConfig.setConfigSettingsAsync(settings).await()
        remoteConfig.setDefaultsAsync(defaults).await()
    }

    override suspend fun fetchAndActivate(): Boolean {
        return remoteConfig.fetchAndActivate().await()
    }

    override suspend fun activate(): Boolean {
        return remoteConfig.activate().await()
    }

    override fun getLong(key: String): Long {
        return remoteConfig.getLong(key)
    }

    override fun getBoolean(key: String): Boolean {
        return remoteConfig.getBoolean(key)
    }

    override fun observeRealTimeUpdates(): Flow<Set<String>> = callbackFlow {
        val registration = remoteConfig.addOnConfigUpdateListener(
            object : ConfigUpdateListener {
                override fun onUpdate(configUpdate: ConfigUpdate) {
                    trySend(configUpdate.updatedKeys)
                }

                override fun onError(error: FirebaseRemoteConfigException) {
                    // Keep the listener alive; transient network errors are retried by the SDK.
                }
            },
        )
        awaitClose { registration.remove() }
    }
}
