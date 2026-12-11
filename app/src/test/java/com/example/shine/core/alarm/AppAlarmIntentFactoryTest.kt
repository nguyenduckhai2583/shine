package com.example.shine.core.alarm

import android.app.Application
import android.content.Context
import android.content.Intent
import com.example.shine.alarm.AlarmConstants
import com.example.shine.feature.alarm.api.AlarmDeepLinks
import com.example.shine.feature.alarm.ringing.AlarmRingingActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class AppAlarmIntentFactoryTest {

    private lateinit var context: Context
    private lateinit var factory: AppAlarmIntentFactory

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        factory = AppAlarmIntentFactory(context)
    }

    @Test
    fun showAlarmsIntent_buildsPackageScopedImplicitIntentWithAlarmsUri() {
        val intent = factory.showAlarmsIntent()

        assertNull(intent.component)
        assertEquals(context.packageName, intent.`package`)
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals(AlarmDeepLinks.ALARMS_URI, intent.data.toString())
        assertEquals(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP,
            intent.flags,
        )
    }

    @Test
    fun ringingIntent_targetsAlarmRingingActivityWithoutDataUri() {
        val intent = factory.ringingIntent("alarm-99")

        assertEquals(AlarmRingingActivity::class.java.name, intent.component?.className)
        assertEquals("alarm-99", intent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID))
        assertNull(intent.data)
        assertEquals(
            Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION,
            intent.flags,
        )
    }
}
