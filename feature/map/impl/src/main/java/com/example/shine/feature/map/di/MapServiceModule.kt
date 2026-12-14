package com.example.shine.feature.map.di

import com.example.shine.feature.map.service.DefaultLocationServiceController
import com.example.shine.feature.map.service.LocationServiceController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class MapServiceModule {

    @Binds
    @Singleton
    abstract fun bindLocationServiceController(
        impl: DefaultLocationServiceController,
    ): LocationServiceController
}
