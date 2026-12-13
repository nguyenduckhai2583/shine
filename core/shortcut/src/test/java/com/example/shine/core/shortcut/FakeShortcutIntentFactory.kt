package com.example.shine.core.shortcut

import android.content.Intent
import androidx.core.net.toUri

class FakeShortcutIntentFactory(
    private val packageName: String = "com.example.shine",
) : ShortcutIntentFactory {

    override fun homeIntent(): Intent =
        Intent(Intent.ACTION_VIEW, "shine://home".toUri()).apply {
            setPackage(packageName)
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

    override fun channelIntent(channelId: String): Intent =
        Intent(Intent.ACTION_VIEW, "https://example.com/chat/channels/$channelId".toUri()).apply {
            setPackage(packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

    override fun dmIntent(dmId: String): Intent =
        Intent(Intent.ACTION_VIEW, "https://example.com/chat/direct-messages/$dmId".toUri()).apply {
            setPackage(packageName)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
}
