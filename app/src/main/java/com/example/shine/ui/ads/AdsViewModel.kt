package com.example.shine.ui.ads

import androidx.lifecycle.viewModelScope
import com.example.shine.core.ads.AdConsentManager
import com.example.shine.core.ads.AdsInitializer
import com.example.shine.core.ads.RewardedAdManager
import com.example.shine.core.ads.model.AdMobConfig
import com.example.shine.core.ads.model.BannerAdState
import com.example.shine.core.common.base.BaseViewModel
import com.example.shine.core.domain.ObserveShouldShowAdsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class AdsViewModel @Inject constructor(
    observeShouldShowAdsUseCase: ObserveShouldShowAdsUseCase,
    adConsentManager: AdConsentManager,
    adsInitializer: AdsInitializer,
    private val rewardedAdManager: RewardedAdManager,
    adMobConfig: AdMobConfig,
) : BaseViewModel() {

    val bannerAdState: StateFlow<BannerAdState> = combine(
        observeShouldShowAdsUseCase(),
        adConsentManager.canRequestAds,
        adsInitializer.isInitialized,
    ) { shouldShowAds, canRequestAds, isInitialized ->
        shouldShowAds && canRequestAds && isInitialized
    }
        .distinctUntilChanged()
        .onEach { enabled ->
            if (enabled) {
                rewardedAdManager.load()
            } else {
                rewardedAdManager.clear()
            }
        }
        .map { enabled ->
            BannerAdState(
                enabled = enabled,
                unitId = adMobConfig.bannerUnitId,
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = BannerAdState(enabled = false, unitId = adMobConfig.bannerUnitId),
        )
}
