package com.example.shine.core.notification.di

import com.example.shine.core.common.notification.FcmTokenProvider
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.notification.FirebaseFcmTokenProvider
import com.example.shine.core.notification.NotificationStartupTask
import com.example.shine.core.notification.session.NotificationSessionPreloadTask
import com.example.shine.core.session.SessionPreloadTask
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
    abstract fun bindFcmTokenProvider(impl: FirebaseFcmTokenProvider): FcmTokenProvider

    @Binds
    @IntoSet
    abstract fun bindNotificationStartupTask(impl: NotificationStartupTask): AppStartupTask

    @Binds
    @IntoSet
    abstract fun bindNotificationSessionPreloadTask(
        impl: NotificationSessionPreloadTask,
    ): SessionPreloadTask
}
