package com.example.shine.core.shortcut.di

import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.core.session.SessionPreloadTask
import com.example.shine.core.shortcut.AppShortcutManager
import com.example.shine.core.shortcut.AppShortcutManagerImpl
import com.example.shine.core.shortcut.session.ShareShortcutPreloadTask
import com.example.shine.core.shortcut.session.ShortcutSessionCleanupTask
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
@Suppress("unused")
abstract class ShortcutModule {

    @Binds
    abstract fun bindAppShortcutManager(impl: AppShortcutManagerImpl): AppShortcutManager

    @Binds
    @IntoSet
    abstract fun bindShareShortcutPreloadTask(impl: ShareShortcutPreloadTask): SessionPreloadTask

    @Binds
    @IntoSet
    abstract fun bindShortcutSessionCleanupTask(impl: ShortcutSessionCleanupTask): SessionCleanupTask
}
