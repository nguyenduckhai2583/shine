package com.example.shine.core.widget

import android.content.Intent

interface WidgetIntentFactory {
    fun homeIntent(): Intent
    fun channelIntent(channelId: String): Intent
}
