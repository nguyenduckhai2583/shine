package com.example.shine.core.di

import com.example.shine.BuildConfig
import com.example.shine.core.ads.model.AdMobConfig
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import com.example.shine.core.network.NetworkConfig
import com.example.shine.core.socket.SocketConfig
import com.example.shine.update.AppVersionProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
object AppConfigModule {

    @Provides
    @Singleton
    fun provideDeepLinkConfig(): DeepLinkConfig = DeepLinkConfig(
        host = BuildConfig.DEEP_LINK_HOST,
    )

    @Provides
    @Singleton
    fun provideNetworkConfig(): NetworkConfig = NetworkConfig(
        baseUrl = BuildConfig.BASE_URL,
        isDebug = BuildConfig.DEBUG,
    )

    @Provides
    @Singleton
    fun provideSocketConfig(): SocketConfig = SocketConfig(
        baseUrl = BuildConfig.BASE_URL,
    )

    @Provides
    @Singleton
    fun provideAppVersionProvider(): AppVersionProvider = AppVersionProvider {
        BuildConfig.VERSION_CODE.toLong()
    }

    @Provides
    @Singleton
    fun provideAdMobConfig(): AdMobConfig = AdMobConfig(
        isDebug = BuildConfig.DEBUG,
        bannerUnitId = BuildConfig.ADMOB_BANNER_UNIT_ID,
        rewardedUnitId = BuildConfig.ADMOB_REWARDED_UNIT_ID,
    )
}
