package com.example.shine.alarm

import com.example.shine.core.model.Alarm

interface AlarmEventHandler {
    fun onRingingStarted(alarmId: String)
    fun onRingingStopped(alarmId: String)
    suspend fun onAlarmTriggered(alarmId: String, isSnooze: Boolean): Alarm?
    suspend fun snooze(alarmId: String)
    suspend fun rescheduleAll()
}
