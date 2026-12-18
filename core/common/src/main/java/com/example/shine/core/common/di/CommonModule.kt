package com.example.shine.core.common.di

import com.example.shine.core.common.network.ConnectivityManagerNetworkMonitor
import com.example.shine.core.common.network.NetworkMonitor
import com.example.shine.core.common.util.AppLifecycleMonitor
import com.example.shine.core.common.util.ProcessAppLifecycleMonitor
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class CommonModule {

    @Binds
    abstract fun bindNetworkMonitor(impl: ConnectivityManagerNetworkMonitor): NetworkMonitor

    @Binds
    abstract fun bindAppLifecycleMonitor(impl: ProcessAppLifecycleMonitor): AppLifecycleMonitor

    companion object {
        @Provides
        @Singleton
        fun provideJson(): Json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
            coerceInputValues = true
        }
    }
}
