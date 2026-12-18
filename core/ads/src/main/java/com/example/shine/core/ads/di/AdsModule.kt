package com.example.shine.core.ads.di

import com.example.shine.core.ads.AdConsentManager
import com.example.shine.core.ads.AdsInitializer
import com.example.shine.core.ads.DefaultAdConsentManager
import com.example.shine.core.ads.DefaultAdsInitializer
import com.example.shine.core.ads.DefaultRewardedAdManager
import com.example.shine.core.ads.RewardedAdManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class AdsModule {

    @Binds
    @Singleton
    abstract fun bindAdConsentManager(impl: DefaultAdConsentManager): AdConsentManager

    @Binds
    @Singleton
    abstract fun bindAdsInitializer(impl: DefaultAdsInitializer): AdsInitializer

    @Binds
    @Singleton
    abstract fun bindRewardedAdManager(impl: DefaultRewardedAdManager): RewardedAdManager
}
