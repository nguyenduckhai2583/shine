package com.example.shine.core.notification.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.notification.NotificationStartupTask
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class NotificationModule {

    @Binds
    @IntoSet
    abstract fun bindNotificationStartupTask(impl: NotificationStartupTask): AppStartupTask
}
