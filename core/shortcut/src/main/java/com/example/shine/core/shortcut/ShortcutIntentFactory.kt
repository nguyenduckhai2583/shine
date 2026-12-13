package com.example.shine.core.shortcut

import android.content.Intent

interface ShortcutIntentFactory {
    fun homeIntent(): Intent
    fun channelIntent(channelId: String): Intent
    fun dmIntent(dmId: String): Intent
}
