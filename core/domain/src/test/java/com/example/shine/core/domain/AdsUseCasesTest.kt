package com.example.shine.core.domain

import android.app.Activity
import com.example.shine.core.ads.RewardedAdManager
import com.example.shine.core.ads.model.AdRewardItem
import com.example.shine.core.model.PaymentEntitlement
import com.example.shine.core.testing.repository.FakePaymentRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.mockito.Mockito.mock

class AdsUseCasesTest {

    @Test
    fun observeShouldShowAds_emitsTrueWhenNoEntitlement_andFalseWhenPurchased() = runTest {
        val paymentRepository = FakePaymentRepository()
        val useCase = ObserveShouldShowAdsUseCaseImpl(paymentRepository)

        assertTrue(useCase().first())

        paymentRepository.setEntitlement(PaymentEntitlement(ownedProductIds = setOf("pro_monthly")))
        assertFalse(useCase().first())
    }

    @Test
    fun runRewardedAction_whenPurchased_grantsImmediatelyWithoutShowingAd() {
        val paymentRepository = FakePaymentRepository().apply {
            setEntitlement(PaymentEntitlement(ownedProductIds = setOf("remove_ads")))
        }
        val rewardedManager = FakeRewardedAdManager()
        val useCase = RunRewardedActionUseCaseImpl(paymentRepository, rewardedManager)

        var grantedCalls = 0
        useCase.execute(
            activity = mock(Activity::class.java),
            onGranted = { grantedCalls += 1 },
        )

        assertEquals(1, grantedCalls)
        assertEquals(0, rewardedManager.showCalls)
    }

    @Test
    fun runRewardedAction_whenNotPurchased_showsRewardedAdAndGrantsOnReward() {
        val paymentRepository = FakePaymentRepository()
        val rewardedManager = FakeRewardedAdManager(grantReward = true)
        val useCase = RunRewardedActionUseCaseImpl(paymentRepository, rewardedManager)

        var grantedCalls = 0
        useCase.execute(
            activity = mock(Activity::class.java),
            onGranted = { grantedCalls += 1 },
        )

        assertEquals(1, rewardedManager.showCalls)
        assertEquals(1, grantedCalls)
    }

    @Test
    fun runRewardedAction_whenNotPurchasedAndAdUnavailable_invokesUnavailableOnly() {
        val paymentRepository = FakePaymentRepository()
        val rewardedManager = FakeRewardedAdManager(grantReward = false)
        val useCase = RunRewardedActionUseCaseImpl(paymentRepository, rewardedManager)

        var grantedCalls = 0
        var unavailableCalls = 0
        useCase.execute(
            activity = mock(Activity::class.java),
            onGranted = { grantedCalls += 1 },
            onUnavailable = { unavailableCalls += 1 },
        )

        assertEquals(1, rewardedManager.showCalls)
        assertEquals(0, grantedCalls)
        assertEquals(1, unavailableCalls)
    }

    private class FakeRewardedAdManager(
        private val grantReward: Boolean = true,
    ) : RewardedAdManager {
        var showCalls: Int = 0
            private set

        override fun load() = Unit

        override fun show(
            activity: Activity,
            onRewarded: (AdRewardItem) -> Unit,
            onDismissed: () -> Unit,
            onUnavailable: () -> Unit,
        ) {
            showCalls += 1
            if (grantReward) {
                onRewarded(AdRewardItem("reward", 1))
                onDismissed()
            } else {
                onUnavailable()
            }
        }

        override fun clear() = Unit
    }
}
