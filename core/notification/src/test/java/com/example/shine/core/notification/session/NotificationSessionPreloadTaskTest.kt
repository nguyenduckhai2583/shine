package com.example.shine.core.notification.session

import com.example.shine.core.testing.repository.FakeNotificationRepository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class NotificationSessionPreloadTaskTest {

    @Test
    fun preload_registersCurrentFcmTokenWithoutBlocking() = runTest {
        val repository = FakeNotificationRepository()
        val task = NotificationSessionPreloadTask(notificationRepository = repository)

        assertFalse(task.awaitCompletion)

        task.preload(workspaceId = "ws-1")

        assertEquals(listOf<String?>(null), repository.registeredTokens)
    }
}
