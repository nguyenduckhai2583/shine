package com.example.shine.core.common.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings

fun Context.openLocationSettings() {
    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
        if (this@openLocationSettings !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { startActivity(intent) }
}
