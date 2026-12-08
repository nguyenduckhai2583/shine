package com.example.shine.core.shortcut

import com.example.shine.core.model.ConversationType

data class ShareShortcutTarget(
    val id: String,
    val name: String,
    val type: ConversationType,
    val avatarUrl: String? = null,
)
