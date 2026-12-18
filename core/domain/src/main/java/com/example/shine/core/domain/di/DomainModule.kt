package com.example.shine.core.domain.di

import com.example.shine.core.domain.ObserveShouldShowAdsUseCase
import com.example.shine.core.domain.ObserveShouldShowAdsUseCaseImpl
import com.example.shine.core.domain.RunRewardedActionUseCase
import com.example.shine.core.domain.RunRewardedActionUseCaseImpl
import com.example.shine.core.domain.SignOutUseCase
import com.example.shine.core.domain.SignOutUseCaseImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class DomainModule {

    @Binds
    @Singleton
    abstract fun bindSignOutUseCase(impl: SignOutUseCaseImpl): SignOutUseCase

    @Binds
    @Singleton
    abstract fun bindObserveShouldShowAdsUseCase(
        impl: ObserveShouldShowAdsUseCaseImpl,
    ): ObserveShouldShowAdsUseCase

    @Binds
    @Singleton
    abstract fun bindRunRewardedActionUseCase(
        impl: RunRewardedActionUseCaseImpl,
    ): RunRewardedActionUseCase
}
