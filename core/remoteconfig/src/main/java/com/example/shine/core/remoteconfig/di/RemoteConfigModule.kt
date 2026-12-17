package com.example.shine.core.remoteconfig.di

import com.example.shine.core.remoteconfig.DefaultRemoteConfigClient
import com.example.shine.core.remoteconfig.RemoteConfigClient
import com.google.firebase.Firebase
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfig
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class RemoteConfigModule {

    @Binds
    @Singleton
    abstract fun bindRemoteConfigClient(impl: DefaultRemoteConfigClient): RemoteConfigClient

    companion object {
        @Provides
        @Singleton
        fun provideFirebaseRemoteConfig(): FirebaseRemoteConfig = Firebase.remoteConfig
    }
}
