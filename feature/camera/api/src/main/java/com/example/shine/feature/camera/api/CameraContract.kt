package com.example.shine.feature.camera.api

import com.example.shine.core.navigation.AuthenticatedNavKey
import com.example.shine.feature.camera.CameraCaptureMode
import com.example.shine.feature.camera.CapturedMedia
import kotlinx.serialization.Serializable

@Serializable
data class CameraCaptureNavKey(
    val resultKey: String,
    val modes: List<CameraCaptureMode> = listOf(CameraCaptureMode.PHOTO),
) : AuthenticatedNavKey

@Serializable
data class CaptureMediaPreviewNavKey(
    val media: CapturedMedia,
    val resultKey: String = "",
) : AuthenticatedNavKey
