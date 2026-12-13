package com.example.shine.core.shortcut

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ShortcutEntryPoint {
    fun shortcutIntentFactory(): ShortcutIntentFactory
}
