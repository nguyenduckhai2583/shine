package com.example.shine.core.common.util

import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.net.toUri

fun Context.openLocationSettings() {
    val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
        if (this@openLocationSettings !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching { startActivity(intent) }
}

fun Context.canPostPromotedNotifications(): Boolean = (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) ||
    (getSystemService(NotificationManager::class.java)?.canPostPromotedNotifications() != false)

fun Context.openPromotedNotificationSettings() {
    val needsNewTask = this !is Activity
    val fallbackIntent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA) {
        val promotedIntent = Intent(Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { startActivity(promotedIntent) }
            .onFailure { runCatching { startActivity(fallbackIntent) } }
    } else {
        runCatching { startActivity(fallbackIntent) }
    }
}

fun Context.openPlayStore(packageName: String = this.packageName) {
    val needsNewTask = this !is Activity
    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        "market://details?id=$packageName".toUri(),
    ).apply {
        if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    val webIntent = Intent(
        Intent.ACTION_VIEW,
        "https://play.google.com/store/apps/details?id=$packageName".toUri(),
    ).apply {
        if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { startActivity(marketIntent) }
        .onFailure { runCatching { startActivity(webIntent) } }
}
