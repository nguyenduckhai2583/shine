package com.example.shine.ui.ads

import android.app.Activity
import com.example.shine.core.ads.AdConsentManager
import com.example.shine.core.ads.AdsInitializer
import com.example.shine.core.ads.RewardedAdManager
import com.example.shine.core.ads.model.AdMobConfig
import com.example.shine.core.ads.model.AdRewardItem
import com.example.shine.core.domain.ObserveShouldShowAdsUseCase
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AdsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun bannerAdState_enablesAndPreloadsRewardedWhenConsentAndInitReady_andClearsWhenPurchased() = runTest {
        val shouldShowAdsFlow = MutableStateFlow(true)
        val adConsentManager = FakeAdConsentManager()
        val adsInitializer = FakeAdsInitializer()
        val rewardedAdManager = FakeRewardedAdManager()
        val viewModel = AdsViewModel(
            observeShouldShowAdsUseCase = object : ObserveShouldShowAdsUseCase {
                override fun invoke(): Flow<Boolean> = shouldShowAdsFlow
            },
            adConsentManager = adConsentManager,
            adsInitializer = adsInitializer,
            rewardedAdManager = rewardedAdManager,
            adMobConfig = AdMobConfig(
                isDebug = true,
                bannerUnitId = "test-banner",
                rewardedUnitId = "test-rewarded",
            ),
        )

        assertFalse(viewModel.bannerAdState.value.enabled)
        assertEquals("test-banner", viewModel.bannerAdState.value.unitId)
        assertEquals(0, rewardedAdManager.loadCalls)

        adConsentManager.canRequestAds.value = true
        adsInitializer.isInitialized.value = true

        assertTrue(viewModel.bannerAdState.value.enabled)
        assertEquals(1, rewardedAdManager.loadCalls)

        shouldShowAdsFlow.value = false

        assertFalse(viewModel.bannerAdState.value.enabled)
        assertTrue(rewardedAdManager.clearCalls >= 1)
    }

    private class FakeAdConsentManager : AdConsentManager {
        override val canRequestAds = MutableStateFlow(false)
        override val isPrivacyOptionsRequired = MutableStateFlow(false)
        override fun gatherConsent(activity: Activity, onComplete: (String?) -> Unit) = Unit
        override fun showPrivacyOptionsForm(activity: Activity, onDismissed: (String?) -> Unit) = Unit
    }

    private class FakeAdsInitializer : AdsInitializer {
        override val isInitialized = MutableStateFlow(false)
        override fun initialize() = Unit
    }

    private class FakeRewardedAdManager : RewardedAdManager {
        var loadCalls = 0
        var clearCalls = 0

        override fun load() {
            loadCalls += 1
        }

        override fun show(
            activity: Activity,
            onRewarded: (AdRewardItem) -> Unit,
            onDismissed: () -> Unit,
            onUnavailable: () -> Unit,
        ) = Unit

        override fun clear() {
            clearCalls += 1
        }
    }
}
