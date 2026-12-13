package com.example.shine.feature.alarm.receiver

import android.app.Application
import android.content.Intent
import com.example.shine.alarm.AlarmConstants
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class, sdk = [33])
class AlarmReceiverManifestTest {

    @Test
    fun alarmActions_resolveToAlarmReceiverInManifest() {
        val context = RuntimeEnvironment.getApplication()
        val packageManager = context.packageManager

        listOf(
            AlarmConstants.ACTION_ALARM_TRIGGERED,
            AlarmConstants.ACTION_ALARM_SNOOZE_TRIGGERED,
        ).forEach { action ->
            val intent = Intent(action).setPackage(context.packageName)
            val resolved = packageManager.queryBroadcastReceivers(intent, 0)
            assertTrue(
                "Expected $action to resolve to AlarmReceiver",
                resolved.any { it.activityInfo.name == AlarmReceiver::class.java.name },
            )
        }
    }
}
