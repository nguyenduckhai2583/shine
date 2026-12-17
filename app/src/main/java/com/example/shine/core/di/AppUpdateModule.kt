package com.example.shine.core.di

import com.example.shine.update.DefaultInAppUpdateManager
import com.example.shine.update.InAppUpdateManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class AppUpdateModule {

    @Binds
    @Singleton
    abstract fun bindInAppUpdateManager(impl: DefaultInAppUpdateManager): InAppUpdateManager
}
