package com.example.shine.alarm

import android.content.Intent
import com.example.shine.core.testing.data.testAlarm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

class AlarmRingingStateHolderTest {

    @Test
    fun initialState_isNull() {
        val holder = AlarmRingingStateHolder()
        assertNull(holder.ringingAlarm.value)
    }

    @Test
    fun setRingingAndClear_updatesStateFlow() {
        val holder = AlarmRingingStateHolder()
        val info = RingingAlarmInfo(alarmId = "alarm-1", label = "Standup", hour = 9, minute = 0)

        holder.setRinging(info)
        assertEquals(info, holder.ringingAlarm.value)

        holder.clear()
        assertNull(holder.ringingAlarm.value)
    }

    @Test
    fun alarmToRingingInfo_mapsFields() {
        val alarm = testAlarm(id = "a-1", hour = 6, minute = 45, label = "Wake up")

        val info = alarm.toRingingInfo()

        assertEquals(
            RingingAlarmInfo(alarmId = "a-1", label = "Wake up", hour = 6, minute = 45),
            info,
        )
    }

    @Test
    fun putRingingInfo_writesExpectedIntentExtras() {
        val intent = mock(Intent::class.java)
        val info = RingingAlarmInfo(alarmId = "alarm-7", label = "Gym", hour = 18, minute = 30)

        intent.putRingingInfo(info)

        verify(intent).putExtra(AlarmConstants.EXTRA_ALARM_ID, "alarm-7")
        verify(intent).putExtra(AlarmConstants.EXTRA_ALARM_LABEL, "Gym")
        verify(intent).putExtra(AlarmConstants.EXTRA_ALARM_HOUR, 18)
        verify(intent).putExtra(AlarmConstants.EXTRA_ALARM_MINUTE, 30)
    }

    @Test
    fun toRingingInfo_readsIntentExtras() {
        val intent = mock(Intent::class.java)
        `when`(intent.getStringExtra(AlarmConstants.EXTRA_ALARM_ID)).thenReturn("alarm-9")
        `when`(intent.getStringExtra(AlarmConstants.EXTRA_ALARM_LABEL)).thenReturn("Meeting")
        `when`(intent.getIntExtra(AlarmConstants.EXTRA_ALARM_HOUR, 0)).thenReturn(14)
        `when`(intent.getIntExtra(AlarmConstants.EXTRA_ALARM_MINUTE, 0)).thenReturn(15)

        val info = intent.toRingingInfo()

        assertEquals(
            RingingAlarmInfo(alarmId = "alarm-9", label = "Meeting", hour = 14, minute = 15),
            info,
        )
    }

    @Test
    fun nullIntent_toRingingInfo_returnsDefaults() {
        val intent: Intent? = null

        val info = intent.toRingingInfo()

        assertEquals(
            RingingAlarmInfo(alarmId = "", label = "", hour = 0, minute = 0),
            info,
        )
    }
}
