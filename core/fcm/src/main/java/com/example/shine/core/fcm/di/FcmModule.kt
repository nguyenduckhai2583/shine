package com.example.shine.core.fcm.di

import com.example.shine.core.fcm.DefaultFcmClient
import com.example.shine.core.fcm.FcmClient
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class FcmModule {

    @Binds
    abstract fun bindFcmClient(impl: DefaultFcmClient): FcmClient
}
