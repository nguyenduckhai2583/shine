package com.example.shine.alarm

import android.content.Intent

interface AlarmIntentFactory {
    fun showAlarmsIntent(): Intent
    fun ringingIntent(alarmId: String): Intent
}
