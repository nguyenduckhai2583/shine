package com.example.shine.core.shortcut

import android.app.Activity
import android.os.Bundle
import dagger.hilt.android.EntryPointAccessors

class ShortcutTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            ShortcutEntryPoint::class.java,
        )
        val targetIntent = entryPoint.shortcutIntentFactory().homeIntent().apply {
            intent?.extras?.let { putExtras(it) }
        }

        startActivity(targetIntent)
        finish()
    }
}
