package com.example.shine.core.di

import com.example.shine.BuildConfig
import com.example.shine.core.navigation.deeplink.DeepLinkConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppNavigationModule {

    @Provides
    @Singleton
    fun provideDeepLinkConfig(): DeepLinkConfig = DeepLinkConfig(
        host = BuildConfig.DEEP_LINK_HOST,
    )
}
