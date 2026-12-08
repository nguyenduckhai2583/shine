package com.example.shine.core.widget.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.core.widget.ChannelsWidgetSyncManager
import com.example.shine.core.widget.session.WidgetSessionCleanupTask
import com.example.shine.core.widget.session.WidgetSessionPreloadTask
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class WidgetModule {

    @Binds
    @IntoSet
    abstract fun bindWidgetSyncStartupTask(impl: ChannelsWidgetSyncManager): AppStartupTask

    @Binds
    @IntoSet
    abstract fun bindWidgetSessionPreloadTask(impl: WidgetSessionPreloadTask): SessionPreloadTask

    @Binds
    @IntoSet
    abstract fun bindWidgetSessionCleanupTask(impl: WidgetSessionCleanupTask): SessionCleanupTask
}
