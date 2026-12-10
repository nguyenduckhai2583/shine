package com.example.shine.core.di

import com.example.shine.core.fcm.FcmEventHandler
import com.example.shine.core.notification.AppFcmEventHandler
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class AppNotificationModule {

    @Binds
    abstract fun bindFcmEventHandler(impl: AppFcmEventHandler): FcmEventHandler
}
