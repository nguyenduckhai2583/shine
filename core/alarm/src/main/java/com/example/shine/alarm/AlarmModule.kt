package com.example.shine.alarm

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class AlarmModule {

    @Binds
    abstract fun bindAlarmScheduler(impl: DefaultAlarmScheduler): AlarmScheduler
}
