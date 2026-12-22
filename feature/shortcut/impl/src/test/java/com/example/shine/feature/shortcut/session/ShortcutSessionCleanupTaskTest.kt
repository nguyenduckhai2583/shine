package com.example.shine.feature.shortcut.session

import com.example.shine.feature.shortcut.api.FakeAppShortcutManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutSessionCleanupTaskTest {

    private val shortcutManager = FakeAppShortcutManager()
    private val task = ShortcutSessionCleanupTask(shortcutManager)

    @Test
    fun cleanUp_removesAllDynamicShortcuts() = runTest {
        task.cleanUp()

        assertEquals(1, shortcutManager.removeAllCalls)
    }
}
