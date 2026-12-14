package com.example.shine.feature.alarm.service

import android.app.Application
import com.example.shine.alarm.AlarmConstants
import com.example.shine.core.testing.data.testAlarm
import com.example.shine.feature.alarm.ringing.AlarmRingingActivity
import com.example.shine.feature.alarm.utils.AlarmServiceConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class AlarmNotificationHelperTest {

    private lateinit var application: Application
    private lateinit var helper: AlarmNotificationHelper

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        helper = AlarmNotificationHelper(context = application)
    }

    @Test
    fun buildInitialRingingNotification_usesRingingActivityIntentAndClearActionData() {
        val notification = helper.buildInitialRingingNotification("alarm-7")

        val contentShadow = shadowOf(notification.contentIntent)
        val fullScreenShadow = shadowOf(notification.fullScreenIntent)
        assertEquals(AlarmRingingActivity::class.java.name, contentShadow.savedIntent.component?.className)
        assertEquals("alarm-7", contentShadow.savedIntent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))
        assertEquals("alarm-7", fullScreenShadow.savedIntent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))

        val snoozeIntent = shadowOf(notification.actions[0].actionIntent).savedIntent
        val dismissIntent = shadowOf(notification.actions[1].actionIntent).savedIntent
        assertNull(snoozeIntent.data)
        assertNull(dismissIntent.data)
        assertEquals("alarm-7", snoozeIntent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))
        assertEquals("alarm-7", dismissIntent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))
    }

    @Test
    fun updateRingingNotification_formatsAlarmTimeAndLabel() {
        val alarm = testAlarm(id = "alarm-7", hour = 6, minute = 5, label = "Standup")

        helper.updateRingingNotification(alarm)

        val manager = application.getSystemService(android.app.NotificationManager::class.java)
        val posted = shadowOf(manager).getNotification(AlarmServiceConstants.RINGING_NOTIFICATION_ID)
        assertEquals("Standup", posted.extras.getCharSequence(android.app.Notification.EXTRA_TITLE))
        assertEquals("06:05", posted.extras.getCharSequence(android.app.Notification.EXTRA_TEXT))
    }
}
