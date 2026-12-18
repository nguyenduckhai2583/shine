package com.example.shine.core.network.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.network.TokenRefreshScheduler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class NetworkBindingsModule {

    @Binds
    @IntoSet
    abstract fun bindTokenRefreshStartupTask(impl: TokenRefreshScheduler): AppStartupTask
}
