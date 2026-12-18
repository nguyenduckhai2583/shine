package com.example.shine.core.ads

import android.app.Activity
import android.content.Context
import com.example.shine.core.ads.model.AdMobConfig
import com.example.shine.core.ads.model.AdRewardItem
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

interface RewardedAdManager {
    fun load()

    fun show(
        activity: Activity,
        onRewarded: (AdRewardItem) -> Unit,
        onDismissed: () -> Unit = {},
        onUnavailable: () -> Unit = {},
    )

    fun clear()
}

internal fun interface LoadedRewardedAd {
    fun show(
        activity: Activity,
        onRewarded: (AdRewardItem) -> Unit,
        onDismissed: () -> Unit,
        onFailedToShow: () -> Unit,
    )
}

@Singleton
internal open class DefaultRewardedAdManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val config: AdMobConfig,
) : RewardedAdManager {

    private var loadedAd: LoadedRewardedAd? = null
    private var isLoading: Boolean = false
    private var isShowing: Boolean = false

    override fun load() {
        val unitId = config.rewardedUnitId
        if (unitId.isBlank() || loadedAd != null || isLoading) return

        isLoading = true
        fetchAd(unitId)
    }

    protected open fun fetchAd(adUnitId: String) {
        RewardedAd.load(
            context,
            adUnitId,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) = onAdLoaded(ad.asLoadedAd())
                override fun onAdFailedToLoad(error: LoadAdError) = onAdFailedToLoad()
            },
        )
    }

    protected fun onAdLoaded(ad: LoadedRewardedAd) {
        isLoading = false
        loadedAd = ad
    }

    protected fun onAdFailedToLoad() {
        isLoading = false
        loadedAd = null
    }

    override fun show(
        activity: Activity,
        onRewarded: (AdRewardItem) -> Unit,
        onDismissed: () -> Unit,
        onUnavailable: () -> Unit,
    ) {
        val ad = loadedAd
        if (isShowing || ad == null) {
            if (ad == null) load()
            onUnavailable()
            return
        }

        isShowing = true
        loadedAd = null

        ad.show(
            activity = activity,
            onRewarded = onRewarded,
            onDismissed = {
                isShowing = false
                onDismissed()
                load()
            },
            onFailedToShow = {
                isShowing = false
                onUnavailable()
                load()
            },
        )
    }

    override fun clear() {
        loadedAd = null
        isLoading = false
        isShowing = false
    }
}

private fun RewardedAd.asLoadedAd(): LoadedRewardedAd =
    LoadedRewardedAd { activity, onRewarded, onDismissed, onFailedToShow ->
        fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                fullScreenContentCallback = null
                onDismissed()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                fullScreenContentCallback = null
                onFailedToShow()
            }
        }
        show(activity) { item ->
            onRewarded(AdRewardItem(type = item.type, amount = item.amount))
        }
    }
