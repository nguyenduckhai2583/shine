package com.example.shine.core.analytics.di

import com.example.shine.core.analytics.AnalyticsTracker
import com.example.shine.core.analytics.CrashReporter
import com.example.shine.core.analytics.DefaultAnalyticsTracker
import com.example.shine.core.analytics.DefaultCrashReporter
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.firebase.crashlytics.crashlytics
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class AnalyticsModule {

    @Binds
    @Singleton
    abstract fun bindCrashReporter(impl: DefaultCrashReporter): CrashReporter

    @Binds
    @Singleton
    abstract fun bindAnalyticsTracker(impl: DefaultAnalyticsTracker): AnalyticsTracker

    companion object {
        @Provides
        @Singleton
        fun provideFirebaseCrashlytics(): FirebaseCrashlytics = Firebase.crashlytics

        @Provides
        @Singleton
        fun provideFirebaseAnalytics(): FirebaseAnalytics = Firebase.analytics
    }
}
