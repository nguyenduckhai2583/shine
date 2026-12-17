package com.example.shine.core.data.repository

import com.example.shine.core.model.AppRemoteConfig
import com.example.shine.core.remoteconfig.RemoteConfigConstants
import com.example.shine.core.testing.util.FakeCrashReporter
import com.example.shine.core.testing.util.FakeRemoteConfigClient
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteConfigRepositoryImplTest {

    private lateinit var client: FakeRemoteConfigClient
    private lateinit var crashReporter: FakeCrashReporter
    private lateinit var repository: RemoteConfigRepositoryImpl

    @Before
    fun setUp() {
        client = FakeRemoteConfigClient()
        crashReporter = FakeCrashReporter()
        repository = RemoteConfigRepositoryImpl(
            remoteConfigClient = client,
            crashReporter = crashReporter,
        )
    }

    @Test
    fun sync_inDebug_setsZeroIntervalAndUpdatesConfig() = runTest {
        client.setLong(RemoteConfigConstants.KEY_MIN_VERSION_CODE, 4L)
        client.setBoolean(RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE, false)

        repository.sync(isDebug = true)

        assertEquals(RemoteConfigConstants.DEBUG_FETCH_INTERVAL_SECONDS, client.configuredFetchIntervalSeconds)
        assertEquals(1, client.fetchAndActivateCalls)
        assertEquals(AppRemoteConfig(minVersionCode = 4L, isMapFeatureEnabled = false), repository.config.value)
    }

    @Test
    fun sync_inRelease_setsProdInterval() = runTest {
        repository.sync(isDebug = false)

        assertEquals(RemoteConfigConstants.PROD_FETCH_INTERVAL_SECONDS, client.configuredFetchIntervalSeconds)
        assertEquals(AppRemoteConfig(), repository.config.value)
    }

    @Test
    fun sync_whenFetchFails_recordsExceptionAndReadsCachedConfig() = runTest {
        client.setLong(RemoteConfigConstants.KEY_MIN_VERSION_CODE, 8L)
        client.setBoolean(RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE, false)
        client.throwOnFetch = IllegalStateException("network down")

        repository.sync(isDebug = true)

        assertEquals(1, crashReporter.recordedExceptions.size)
        assertEquals(
            AppRemoteConfig(minVersionCode = 8L, isMapFeatureEnabled = false),
            repository.config.value,
        )
    }

    @Test
    fun observeRealTimeUpdates_activatesAndUpdatesConfigFlow() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher()) {
            repository.observeRealTimeUpdates().collect()
        }

        client.setLong(RemoteConfigConstants.KEY_MIN_VERSION_CODE, 10L)
        client.setBoolean(RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE, false)
        client.emitRealTimeUpdate(
            setOf(
                RemoteConfigConstants.KEY_MIN_VERSION_CODE,
                RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE,
            ),
        )

        assertEquals(1, client.activateCalls)
        assertEquals(10L, repository.config.value.minVersionCode)
        assertFalse(repository.config.value.isMapFeatureEnabled)
        assertTrue(crashReporter.recordedExceptions.isEmpty())
    }
}
