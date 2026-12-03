package com.example.shine.core.location.di

import com.example.shine.core.location.FusedLocationClient
import com.example.shine.core.location.LocationClient
import com.example.shine.core.location.LocationServiceController
import com.example.shine.core.location.LocationServiceControllerImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class CoreLocationModule {

    @Binds
    @Singleton
    internal abstract fun bindLocationClient(
        impl: FusedLocationClient,
    ): LocationClient

    @Binds
    @Singleton
    internal abstract fun bindLocationServiceController(
        impl: LocationServiceControllerImpl,
    ): LocationServiceController
}
