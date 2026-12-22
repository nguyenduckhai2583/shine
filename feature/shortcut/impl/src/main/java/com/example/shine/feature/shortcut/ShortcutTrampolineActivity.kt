package com.example.shine.feature.shortcut

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.example.shine.feature.home.api.HomeIntent
import com.example.shine.feature.shortcut.api.ShortcutConstants

class ShortcutTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetIntent = HomeIntent.create(
            context = this,
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP,
        ).apply {
            val action = intent?.getStringExtra(ShortcutConstants.EXTRA_SHORTCUT_ACTION)
            if (action in ALLOWED_SHORTCUT_ACTIONS) {
                putExtra(ShortcutConstants.EXTRA_SHORTCUT_ACTION, action)
            }
        }

        startActivity(targetIntent)
        finish()
    }

    private companion object {
        val ALLOWED_SHORTCUT_ACTIONS = setOf(
            ShortcutConstants.ACTION_OPEN_PROFILE,
        )
    }
}
