package com.example.shine.core.crashlytics.di

import com.example.shine.core.crashlytics.CrashReporter
import com.example.shine.core.crashlytics.DefaultCrashReporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class CrashlyticsModule {

    @Binds
    abstract fun bindCrashReporter(impl: DefaultCrashReporter): CrashReporter
}
