package com.example.shine.update

import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import kotlinx.coroutines.flow.Flow

interface InAppUpdateRequest

sealed interface InAppUpdateCheckResult {
    data object NoUpdate : InAppUpdateCheckResult
    data object Downloaded : InAppUpdateCheckResult
    data class StartImmediate(val request: InAppUpdateRequest) : InAppUpdateCheckResult
    data class StartFlexible(val request: InAppUpdateRequest) : InAppUpdateCheckResult
    data object Unavailable : InAppUpdateCheckResult
}

interface InAppUpdateManager {
    fun observeInstallDownloaded(): Flow<Unit>
    suspend fun checkForUpdate(isForceUpdateRequired: Boolean): InAppUpdateCheckResult
    fun startUpdateFlow(
        request: InAppUpdateRequest,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ): Boolean
    suspend fun completeUpdate()
}
