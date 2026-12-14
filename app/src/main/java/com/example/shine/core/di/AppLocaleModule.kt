package com.example.shine.core.di

import com.example.shine.core.data.locale.AppLocaleManager
import com.example.shine.core.locale.AppCompatLocaleManager
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class AppLocaleModule {

    @Binds
    abstract fun bindAppLocaleManager(impl: AppCompatLocaleManager): AppLocaleManager
}
