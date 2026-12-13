package com.example.shine.core.di

import com.example.shine.core.shortcut.AppShortcutDelegate
import com.example.shine.core.shortcut.AppShortcutIntentFactory
import com.example.shine.core.shortcut.ShortcutDelegate
import com.example.shine.core.shortcut.ShortcutIntentFactory
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class AppShortcutModule {

    @Binds
    abstract fun bindShortcutDelegate(impl: AppShortcutDelegate): ShortcutDelegate

    @Binds
    abstract fun bindShortcutIntentFactory(impl: AppShortcutIntentFactory): ShortcutIntentFactory
}
