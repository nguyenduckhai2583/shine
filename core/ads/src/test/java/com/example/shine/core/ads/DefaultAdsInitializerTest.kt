package com.example.shine.core.ads

import android.content.Context
import com.example.shine.core.ads.model.AdMobConfig
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

@OptIn(ExperimentalCoroutinesApi::class)
class DefaultAdsInitializerTest {

    @Test
    fun initialize_whenCalledMultipleTimes_startsMobileAdsOnlyOnce() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val initializer = TestableAdsInitializer(
            config = AdMobConfig(
                isDebug = true,
                bannerUnitId = "banner",
                rewardedUnitId = "rewarded",
                testDeviceIds = listOf("TEST_DEVICE_1"),
            ),
            applicationScope = TestScope(dispatcher),
            ioDispatcher = dispatcher,
        )

        assertFalse(initializer.isInitialized.value)

        initializer.initialize()
        initializer.initialize()
        advanceUntilIdle()

        assertEquals(1, initializer.startCalls)
        assertEquals(listOf("TEST_DEVICE_1"), initializer.receivedTestIds)
        assertTrue(initializer.isInitialized.value)
    }

    @Test
    fun initialize_whenReleaseBuild_doesNotPassTestDeviceIds() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val initializer = TestableAdsInitializer(
            config = AdMobConfig(
                isDebug = false,
                bannerUnitId = "banner",
                rewardedUnitId = "rewarded",
                testDeviceIds = listOf("TEST_DEVICE_1"),
            ),
            applicationScope = TestScope(dispatcher),
            ioDispatcher = dispatcher,
        )

        initializer.initialize()
        advanceUntilIdle()

        assertEquals(emptyList<String>(), initializer.receivedTestIds)
        assertTrue(initializer.isInitialized.value)
    }

    private class TestableAdsInitializer(
        config: AdMobConfig,
        applicationScope: CoroutineScope,
        ioDispatcher: CoroutineDispatcher,
    ) : DefaultAdsInitializer(
        context = mock(Context::class.java),
        config = config,
        applicationScope = applicationScope,
        ioDispatcher = ioDispatcher,
    ) {
        var startCalls = 0
            private set
        var receivedTestIds: List<String>? = null
            private set

        override fun startMobileAdsSdk(testDeviceIds: List<String>) {
            startCalls += 1
            receivedTestIds = testDeviceIds
            onSdkInitialized()
        }
    }
}
