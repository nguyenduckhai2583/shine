package com.example.shine.core.fcm.di

import com.example.shine.core.fcm.FcmTokenProvider
import com.example.shine.core.fcm.FcmTokenProviderImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class FcmModule {

    @Binds
    abstract fun bindFcmTokenProvider(impl: FcmTokenProviderImpl): FcmTokenProvider
}
