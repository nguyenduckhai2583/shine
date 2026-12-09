package com.example.shine.core.di

import com.example.shine.core.common.crash.CrashReporter
import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.crash.CrashlyticsStartupTask
import com.example.shine.core.crash.FirebaseCrashReporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
abstract class AppCrashlyticsModule {

    @Binds
    abstract fun bindCrashReporter(impl: FirebaseCrashReporter): CrashReporter

    @Binds
    @IntoSet
    abstract fun bindCrashlyticsStartupTask(impl: CrashlyticsStartupTask): AppStartupTask
}
