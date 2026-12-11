package com.example.shine.alarm

import android.app.AlarmManager
import android.app.Application
import android.app.PendingIntent
import android.content.Intent
import com.example.shine.core.testing.data.testAlarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [30])
class AlarmSchedulerImplTest {

    private class FakeAlarmIntentFactory(
        private val application: Application,
    ) : AlarmIntentFactory {
        override fun showAlarmsIntent(): Intent =
            Intent("com.example.shine.TEST_SHOW_ALARMS").setPackage(application.packageName)

        override fun ringingIntent(alarmId: String): Intent =
            Intent("com.example.shine.TEST_RINGING")
                .setPackage(application.packageName)
                .putExtra(AlarmConstants.EXTRA_ALARM_ID, alarmId)
    }

    private lateinit var application: Application
    private lateinit var alarmManager: AlarmManager
    private lateinit var scheduler: AlarmSchedulerImpl

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        alarmManager = application.getSystemService(AlarmManager::class.java)
        scheduler = AlarmSchedulerImpl(
            context = application,
            alarmIntentFactory = FakeAlarmIntentFactory(application),
        )
    }

    @Test
    fun scheduleMultipleAlarms_keepsEachPendingIntentDistinctByRequestCode() {
        scheduler.schedule(testAlarm(id = "alarm-1", hour = 7, minute = 0, isEnabled = true))
        scheduler.schedule(testAlarm(id = "alarm-2", hour = 8, minute = 0, isEnabled = true))

        val firstPendingIntent = findScheduledPendingIntent("alarm-1")
        val secondPendingIntent = findScheduledPendingIntent("alarm-2")
        assertNotNull(firstPendingIntent)
        assertNotNull(secondPendingIntent)

        val firstShadow = shadowOf(firstPendingIntent!!)
        val secondShadow = shadowOf(secondPendingIntent!!)
        assertEquals("alarm-1".hashCode(), firstShadow.requestCode)
        assertEquals("alarm-2".hashCode(), secondShadow.requestCode)
        assertNull(firstShadow.savedIntent.data)
        assertNull(secondShadow.savedIntent.data)
        assertEquals("alarm-1", firstShadow.savedIntent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))
        assertEquals("alarm-2", secondShadow.savedIntent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))

        val showIntent = alarmManager.nextAlarmClock?.showIntent
        assertNotNull(showIntent)
        assertEquals("com.example.shine.TEST_SHOW_ALARMS", shadowOf(showIntent!!).savedIntent.action)
    }

    @Test
    fun cancelAlarm_cancelsOnlyMatchingAlarmByRequestCode() {
        scheduler.schedule(testAlarm(id = "alarm-1", hour = 7, minute = 0, isEnabled = true))
        scheduler.schedule(testAlarm(id = "alarm-2", hour = 8, minute = 0, isEnabled = true))

        scheduler.cancel("alarm-1")

        assertNull(findScheduledPendingIntent("alarm-1"))
        val remaining = findScheduledPendingIntent("alarm-2")
        assertNotNull(remaining)
        assertEquals("alarm-2", shadowOf(remaining!!).savedIntent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))
    }

    private fun findScheduledPendingIntent(alarmId: String): PendingIntent? =
        PendingIntent.getBroadcast(
            application,
            alarmId.hashCode(),
            Intent(application, AlarmReceiver::class.java).apply {
                action = AlarmConstants.ACTION_ALARM_TRIGGERED
            },
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
}
