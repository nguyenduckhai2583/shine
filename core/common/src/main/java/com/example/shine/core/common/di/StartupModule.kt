package com.example.shine.core.common.di

import com.example.shine.core.common.startup.AppStartupTask
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class StartupModule {

    @Multibinds
    abstract fun bindAppStartupTasks(): Set<@JvmSuppressWildcards AppStartupTask>
}
