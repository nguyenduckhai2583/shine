package com.example.shine.core.remoteconfig

import com.google.android.gms.tasks.Tasks
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.ArgumentMatchers.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class DefaultRemoteConfigClientTest {

    private lateinit var firebaseRemoteConfig: FirebaseRemoteConfig
    private lateinit var client: DefaultRemoteConfigClient

    @Before
    fun setUp() {
        firebaseRemoteConfig = mock(FirebaseRemoteConfig::class.java)
        client = DefaultRemoteConfigClient(firebaseRemoteConfig)
    }

    @Test
    fun configure_appliesSettingsAndDefaults() = runTest {
        val defaults = mapOf<String, Any>(
            RemoteConfigConstants.KEY_MIN_VERSION_CODE to 1L,
            RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE to true,
        )
        `when`(firebaseRemoteConfig.setConfigSettingsAsync(any(FirebaseRemoteConfigSettings::class.java)))
            .thenReturn(Tasks.forResult(null))
        `when`(firebaseRemoteConfig.setDefaultsAsync(defaults))
            .thenReturn(Tasks.forResult(null))

        client.configure(defaults = defaults, minimumFetchIntervalSeconds = 0L)

        verify(firebaseRemoteConfig).setConfigSettingsAsync(any(FirebaseRemoteConfigSettings::class.java))
        verify(firebaseRemoteConfig).setDefaultsAsync(defaults)
    }

    @Test
    fun fetchAndActivate_returnsResultFromSdk() = runTest {
        `when`(firebaseRemoteConfig.fetchAndActivate()).thenReturn(Tasks.forResult(true))

        val activated = client.fetchAndActivate()

        assertTrue(activated)
        verify(firebaseRemoteConfig).fetchAndActivate()
    }

    @Test
    fun getLongAndGetBoolean_forwardToSdk() {
        `when`(firebaseRemoteConfig.getLong(RemoteConfigConstants.KEY_MIN_VERSION_CODE)).thenReturn(5L)
        `when`(firebaseRemoteConfig.getBoolean(RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE)).thenReturn(false)

        assertEquals(5L, client.getLong(RemoteConfigConstants.KEY_MIN_VERSION_CODE))
        assertEquals(false, client.getBoolean(RemoteConfigConstants.KEY_ENABLE_MAP_FEATURE))
    }
}
