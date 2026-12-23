package com.example.shine.feature.recorder

data class VoiceRecording(
    val id: String,
    val filePath: String,
    val displayName: String,
    val createdAtMillis: Long,
    val durationMillis: Long,
)
