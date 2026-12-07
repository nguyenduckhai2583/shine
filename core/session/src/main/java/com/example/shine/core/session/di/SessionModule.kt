package com.example.shine.core.session.di

import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.core.session.SessionPreloadTask
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

@Module
@InstallIn(SingletonComponent::class)
abstract class SessionModule {

    @Multibinds
    abstract fun bindSessionPreloadTasks(): Set<@JvmSuppressWildcards SessionPreloadTask>

    @Multibinds
    abstract fun bindSessionCleanupTasks(): Set<@JvmSuppressWildcards SessionCleanupTask>
}
