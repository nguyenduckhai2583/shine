package com.example.shine.feature.shortcut

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.example.shine.feature.home.api.HomeIntent

class ShortcutTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val targetIntent = HomeIntent.create(
            context = this,
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP,
        ).apply {
            intent?.extras?.let { putExtras(it) }
        }

        startActivity(targetIntent)
        finish()
    }
}
