package com.example.shine.core.di

import com.example.shine.alarm.AlarmEventHandler
import com.example.shine.alarm.AlarmIntentFactory
import com.example.shine.core.alarm.AppAlarmEventHandler
import com.example.shine.core.alarm.AppAlarmIntentFactory
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class AppAlarmModule {

    @Binds
    abstract fun bindAlarmEventHandler(impl: AppAlarmEventHandler): AlarmEventHandler

    @Binds
    abstract fun bindAlarmIntentFactory(impl: AppAlarmIntentFactory): AlarmIntentFactory
}
