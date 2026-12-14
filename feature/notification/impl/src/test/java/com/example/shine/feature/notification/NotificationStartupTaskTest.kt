package com.example.shine.feature.notification

import android.app.NotificationManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class NotificationStartupTaskTest {

    @Test
    fun start_createsDefaultNotificationChannel() {
        val context = RuntimeEnvironment.getApplication()
        val channelManager = NotificationChannelManager(context)
        val task = NotificationStartupTask(channelManager)

        task.start()

        val notificationManager = context.getSystemService(NotificationManager::class.java)
        val channelId = context.getString(R.string.default_notification_channel_id)
        val channel = notificationManager.getNotificationChannel(channelId)
        assertNotNull(channel)
        assertEquals(
            context.getString(R.string.notification_channel_general_name),
            channel.name.toString(),
        )
    }
}
