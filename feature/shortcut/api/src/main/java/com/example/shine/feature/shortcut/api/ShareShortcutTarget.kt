package com.example.shine.feature.shortcut.api

import com.example.shine.core.model.ConversationType

data class ShareShortcutTarget(
    val id: String,
    val name: String,
    val type: ConversationType,
    val avatarUrl: String? = null,
)
