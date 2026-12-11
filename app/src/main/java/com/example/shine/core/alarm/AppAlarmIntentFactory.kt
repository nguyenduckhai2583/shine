package com.example.shine.core.alarm

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import com.example.shine.alarm.AlarmIntentFactory
import com.example.shine.feature.alarm.api.AlarmDeepLinks
import com.example.shine.feature.alarm.ringing.AlarmRingingActivity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppAlarmIntentFactory @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmIntentFactory {

    override fun showAlarmsIntent(): Intent =
        Intent(Intent.ACTION_VIEW, AlarmDeepLinks.ALARMS_URI.toUri()).apply {
            setPackage(context.packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

    override fun ringingIntent(alarmId: String): Intent =
        AlarmRingingActivity.createIntent(context, alarmId)
}
