package com.example.shine.feature.map.service

import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.IntentFilter
import androidx.core.app.NotificationCompat
import com.example.shine.core.model.LocationData
import com.example.shine.feature.map.R
import com.example.shine.feature.map.api.MapDeepLinks
import com.example.shine.feature.map.utils.LocationServiceConstants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class LocationNotificationHelperTest {

    private lateinit var application: Application
    private lateinit var helper: LocationNotificationHelper

    @Before
    fun setUp() {
        application = RuntimeEnvironment.getApplication()
        helper = LocationNotificationHelper(context = application)
    }

    @Test
    fun buildTrackingNotification_withoutLocation_setsBigTextLiveUpdateAttributesAndActions() {
        val startedAt = 1_700_000_000_000L

        val notification = helper.buildTrackingNotification(startedAtMillis = startedAt)

        assertTrue((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0)
        assertTrue(notification.extras.getBoolean(NotificationCompat.EXTRA_REQUEST_PROMOTED_ONGOING))
        assertTrue(notification.extras.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER))
        assertEquals(startedAt, notification.`when`)
        assertEquals(
            application.getString(R.string.location_notification_title),
            notification.extras.getCharSequence(Notification.EXTRA_TITLE),
        )
        assertEquals(
            application.getString(R.string.location_notification_summary),
            notification.extras.getCharSequence(Notification.EXTRA_SUMMARY_TEXT),
        )
        assertEquals(
            application.getString(R.string.location_notification_locating),
            notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
        )

        val stopIntent = shadowOf(notification.actions.single().actionIntent).savedIntent
        assertEquals(LocationServiceConstants.ACTION_STOP_TRACKING, stopIntent.action)
        val dismissIntent = shadowOf(notification.deleteIntent).savedIntent
        assertEquals(LocationServiceConstants.ACTION_NOTIFICATION_DISMISSED, dismissIntent.action)
    }

    @Test
    fun notifyTrackingNotification_withLocation_postsBigTextCoordinatesAndAccuracy() {
        val startedAt = 1_700_000_000_000L
        val location = LocationData(latitude = 10.7769, longitude = 106.7009, accuracyMeters = 8.4f)

        helper.notifyTrackingNotification(location = location, startedAtMillis = startedAt)

        val manager = application.getSystemService(NotificationManager::class.java)
        val posted = shadowOf(manager).getNotification(LocationServiceConstants.TRACKING_NOTIFICATION_ID)
        assertNotNull(posted)
        assertEquals(startedAt, posted.`when`)
        val expectedBigText = listOf(
            application.getString(R.string.location_notification_coordinates_line, 10.7769, 106.7009),
            application.getString(R.string.location_notification_accuracy_line, 8),
        ).joinToString("\n")
        assertEquals(expectedBigText, posted.extras.getCharSequence(Notification.EXTRA_BIG_TEXT))
    }

    @Test
    fun buildTrackingNotification_whenShowMapActivityResolved_setsShowMapContentIntent() {
        val component = ComponentName(application.packageName, "com.example.shine.MainActivity")
        val shadowPm = shadowOf(application.packageManager)
        shadowPm.addActivityIfNotPresent(component)
        shadowPm.addIntentFilterForActivity(component, IntentFilter(MapDeepLinks.ACTION_SHOW_MAP))

        val notification = helper.buildTrackingNotification(startedAtMillis = 1_700_000_000_000L)

        val contentIntent = shadowOf(notification.contentIntent).savedIntent
        assertEquals(MapDeepLinks.ACTION_SHOW_MAP, contentIntent.action)
        assertEquals(application.packageName, contentIntent.`package`)
    }
}
