package com.example.shine.feature.shortcut.session

import com.example.shine.core.session.SessionCleanupTask
import com.example.shine.feature.shortcut.api.AppShortcutManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ShortcutSessionCleanupTask @Inject constructor(
    private val shortcutManager: AppShortcutManager,
) : SessionCleanupTask {

    override suspend fun cleanUp() {
        shortcutManager.removeAllDynamicShortcuts()
    }
}
