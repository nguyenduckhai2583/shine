package com.example.shine.core.location.di

import com.example.shine.core.location.DefaultLocationClient
import com.example.shine.core.location.LocationClient
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class LocationModule {

    @Binds
    @Singleton
    abstract fun bindLocationClient(impl: DefaultLocationClient): LocationClient
}
