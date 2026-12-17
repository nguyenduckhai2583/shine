package com.example.shine.core.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.remoteconfig.RemoteConfigStartupTask
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class AppRemoteConfigModule {

    @Binds
    @IntoSet
    abstract fun bindRemoteConfigStartupTask(impl: RemoteConfigStartupTask): AppStartupTask
}
