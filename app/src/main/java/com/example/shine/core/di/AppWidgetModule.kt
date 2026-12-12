package com.example.shine.core.di

import com.example.shine.core.widget.AppWidgetDelegate
import com.example.shine.core.widget.AppWidgetIntentFactory
import com.example.shine.core.widget.WidgetDelegate
import com.example.shine.core.widget.WidgetIntentFactory
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class AppWidgetModule {

    @Binds
    abstract fun bindWidgetDelegate(impl: AppWidgetDelegate): WidgetDelegate

    @Binds
    abstract fun bindWidgetIntentFactory(impl: AppWidgetIntentFactory): WidgetIntentFactory
}
