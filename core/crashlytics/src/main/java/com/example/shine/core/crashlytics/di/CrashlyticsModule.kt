package com.example.shine.core.crashlytics.di

import com.example.shine.core.crashlytics.CrashReporter
import com.example.shine.core.crashlytics.FirebaseCrashReporter
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class CrashlyticsModule {

    @Binds
    abstract fun bindCrashReporter(impl: FirebaseCrashReporter): CrashReporter
}
