package com.example.shine.core.ads

import android.app.Activity
import android.content.Context
import com.example.shine.core.ads.model.AdMobConfig
import com.example.shine.core.ads.model.AdRewardItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

class DefaultRewardedAdManagerTest {

    private val testConfig = AdMobConfig(
        isDebug = true,
        bannerUnitId = "test-banner",
        rewardedUnitId = "test-rewarded",
    )

    @Test
    fun load_whenSuccessful_skipsDuplicateLoad() {
        val fakeAd = FakeLoadedRewardedAd()
        val manager = TestableRewardedAdManager(testConfig) { completeLoad(fakeAd) }

        manager.load()
        manager.load()

        assertEquals(1, manager.fetchCalls)
    }

    @Test
    fun show_whenNotLoaded_triggersUnavailableAndStartsPreload() {
        var unavailableCalls = 0
        val manager = TestableRewardedAdManager(testConfig) {}

        manager.show(
            activity = mock(Activity::class.java),
            onRewarded = {},
            onUnavailable = { unavailableCalls += 1 },
        )

        assertEquals(1, unavailableCalls)
        assertEquals(1, manager.fetchCalls)
    }

    @Test
    fun show_whenReady_grantsRewardDismissesAndPreloadsNextAd() {
        val fakeAd = FakeLoadedRewardedAd()
        val manager = TestableRewardedAdManager(testConfig) {
            if (fetchCalls == 1) completeLoad(fakeAd)
        }
        manager.load()

        var grantedReward: AdRewardItem? = null
        var dismissed = false
        manager.show(
            activity = mock(Activity::class.java),
            onRewarded = { grantedReward = it },
            onDismissed = { dismissed = true },
        )

        fakeAd.dispatchReward(AdRewardItem(type = "coins", amount = 1))
        fakeAd.dispatchDismiss()

        assertEquals(AdRewardItem("coins", 1), grantedReward)
        assertTrue(dismissed)
        assertEquals(2, manager.fetchCalls)
    }

    @Test
    fun clear_dropsLoadedAdSoSubsequentShowIsUnavailable() {
        val manager = TestableRewardedAdManager(testConfig) {
            if (fetchCalls == 1) completeLoad(FakeLoadedRewardedAd())
        }
        manager.load()
        manager.clear()

        var unavailableCalls = 0
        manager.show(
            activity = mock(Activity::class.java),
            onRewarded = {},
            onUnavailable = { unavailableCalls += 1 },
        )

        assertEquals(1, unavailableCalls)
        assertEquals(2, manager.fetchCalls)
    }

    private class TestableRewardedAdManager(
        config: AdMobConfig,
        private val onFetch: TestableRewardedAdManager.() -> Unit,
    ) : DefaultRewardedAdManager(mock(Context::class.java), config) {
        var fetchCalls = 0
            private set

        override fun fetchAd(adUnitId: String) {
            fetchCalls += 1
            onFetch()
        }

        fun completeLoad(ad: LoadedRewardedAd) = onAdLoaded(ad)
    }

    private class FakeLoadedRewardedAd : LoadedRewardedAd {
        private var rewardCallback: ((AdRewardItem) -> Unit)? = null
        private var dismissCallback: (() -> Unit)? = null

        override fun show(
            activity: Activity,
            onRewarded: (AdRewardItem) -> Unit,
            onDismissed: () -> Unit,
            onFailedToShow: () -> Unit,
        ) {
            rewardCallback = onRewarded
            dismissCallback = onDismissed
        }

        fun dispatchReward(item: AdRewardItem) {
            rewardCallback?.invoke(item)
        }

        fun dispatchDismiss() {
            dismissCallback?.invoke()
        }
    }
}
