package com.example.shine.feature.shortcut.di

import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.feature.shortcut.DefaultAppShortcutManager
import com.example.shine.feature.shortcut.api.AppShortcutManager
import com.example.shine.feature.shortcut.session.ShareShortcutPreloadTask
import com.example.shine.feature.shortcut.session.ShortcutSessionCleanupTask
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
internal abstract class ShortcutModule {

    @Binds
    abstract fun bindAppShortcutManager(impl: DefaultAppShortcutManager): AppShortcutManager

    @Binds
    @IntoSet
    abstract fun bindShareShortcutPreloadTask(impl: ShareShortcutPreloadTask): SessionPreloadTask

    @Binds
    @IntoSet
    abstract fun bindShortcutSessionCleanupTask(impl: ShortcutSessionCleanupTask): SessionCleanupTask
}
