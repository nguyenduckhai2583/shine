package com.example.shine.feature.notification.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.feature.notification.NotificationStartupTask
import com.example.shine.feature.notification.session.NotificationSessionCleanupTask
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class NotificationModule {

    @Binds
    @IntoSet
    abstract fun bindNotificationStartupTask(impl: NotificationStartupTask): AppStartupTask

    @Binds
    @IntoSet
    abstract fun bindNotificationSessionCleanupTask(impl: NotificationSessionCleanupTask): SessionCleanupTask
}
