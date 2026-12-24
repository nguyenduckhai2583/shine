package com.example.shine.feature.notification.session

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NotificationSessionCleanupTaskTest {

    private lateinit var application: Application
    private lateinit var notificationManager: NotificationManager

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        notificationManager = application.getSystemService(NotificationManager::class.java)
    }

    @Test
    fun cleanUp_cancelsAllPostedNotifications() = runTest {
        notificationManager.notify(1, Notification.Builder(application, "shine_general").build())
        notificationManager.notify(2, Notification.Builder(application, "shine_general").build())

        NotificationSessionCleanupTask(application).cleanUp()

        assertTrue(shadowOf(notificationManager).allNotifications.isEmpty())
    }
}
