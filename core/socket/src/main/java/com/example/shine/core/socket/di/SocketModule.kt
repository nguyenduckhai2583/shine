package com.example.shine.core.socket.di

import com.example.shine.core.common.startup.AppStartupTask
import com.example.shine.core.socket.SocketConfig
import com.example.shine.core.socket.SocketEventDeduplicator
import com.example.shine.core.socket.SocketEventDeduplicatorImpl
import com.example.shine.core.socket.SocketLifecycleManager
import com.example.shine.core.socket.SocketService
import com.example.shine.core.socket.SocketServiceImpl
import com.example.shine.core.socket.client.SocketClient
import com.example.shine.core.socket.client.SocketIoClientImpl
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class SocketModule {

    @Binds
    abstract fun bindSocketService(impl: SocketServiceImpl): SocketService

    @Binds
    abstract fun bindSocketEventDeduplicator(impl: SocketEventDeduplicatorImpl): SocketEventDeduplicator

    @Binds
    @IntoSet
    abstract fun bindSocketLifecycleStartupTask(impl: SocketLifecycleManager): AppStartupTask

    companion object {
        @Provides
        @Singleton
        fun provideSocketClient(
            impl: SocketIoClientImpl,
            config: SocketConfig,
        ): SocketClient {
            impl.init(config.baseUrl)
            return impl
        }
    }
}
