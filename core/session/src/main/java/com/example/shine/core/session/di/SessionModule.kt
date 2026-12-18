package com.example.shine.core.session.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.session.DefaultSessionPreloader
import com.example.shine.core.session.SessionCleaner
import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.core.session.SessionPreloader
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class SessionModule {

    @Multibinds
    abstract fun bindSessionPreloadTasks(): Set<@JvmSuppressWildcards SessionPreloadTask>

    @Multibinds
    abstract fun bindSessionCleanupTasks(): Set<@JvmSuppressWildcards SessionCleanupTask>

    @Binds
    abstract fun bindSessionPreloader(impl: DefaultSessionPreloader): SessionPreloader

    @Binds
    @IntoSet
    abstract fun bindSessionCleanerStartupTask(impl: SessionCleaner): AppStartupTask
}
