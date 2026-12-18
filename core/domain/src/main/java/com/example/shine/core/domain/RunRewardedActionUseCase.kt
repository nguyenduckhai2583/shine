package com.example.shine.core.domain

import android.app.Activity
import com.example.shine.core.ads.RewardedAdManager
import com.example.shine.core.data.repository.PaymentRepository
import javax.inject.Inject

interface RunRewardedActionUseCase {
    fun execute(
        activity: Activity,
        onGranted: () -> Unit,
        onUnavailable: () -> Unit = {},
    )
}

class RunRewardedActionUseCaseImpl @Inject constructor(
    private val paymentRepository: PaymentRepository,
    private val rewardedAdManager: RewardedAdManager,
) : RunRewardedActionUseCase {

    override fun execute(
        activity: Activity,
        onGranted: () -> Unit,
        onUnavailable: () -> Unit,
    ) {
        if (paymentRepository.entitlement.value.isAdFree()) {
            onGranted()
            return
        }
        rewardedAdManager.show(
            activity = activity,
            onRewarded = { onGranted() },
            onUnavailable = onUnavailable,
        )
    }
}
