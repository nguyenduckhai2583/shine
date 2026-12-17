package com.example.shine.update

import android.content.Context
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.google.android.play.core.ktx.requestAppUpdateInfo
import com.google.android.play.core.ktx.requestCompleteUpdate
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import javax.inject.Inject
import javax.inject.Singleton

private class PlayInAppUpdateRequest(
    val info: AppUpdateInfo,
    @AppUpdateType val updateType: Int,
) : InAppUpdateRequest

@Singleton
class DefaultInAppUpdateManager @Inject constructor(
    @ApplicationContext context: Context,
) : InAppUpdateManager {

    private val appUpdateManager: AppUpdateManager = AppUpdateManagerFactory.create(context)

    override fun observeInstallDownloaded(): Flow<Unit> = callbackFlow {
        val listener = InstallStateUpdatedListener { state ->
            if (state.installStatus() == InstallStatus.DOWNLOADED) {
                trySend(Unit)
            }
        }
        appUpdateManager.registerListener(listener)
        awaitClose {
            appUpdateManager.unregisterListener(listener)
        }
    }

    override suspend fun checkForUpdate(isForceUpdateRequired: Boolean): InAppUpdateCheckResult {
        val info = try {
            appUpdateManager.requestAppUpdateInfo()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return if (isForceUpdateRequired) {
                InAppUpdateCheckResult.Unavailable
            } else {
                InAppUpdateCheckResult.NoUpdate
            }
        }

        val availability = info.updateAvailability()
        return when {
            availability == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> {
                InAppUpdateCheckResult.StartImmediate(
                    PlayInAppUpdateRequest(info = info, updateType = AppUpdateType.IMMEDIATE),
                )
            }

            info.installStatus() == InstallStatus.DOWNLOADED -> {
                InAppUpdateCheckResult.Downloaded
            }

            isForceUpdateRequired -> {
                if (availability == UpdateAvailability.UPDATE_AVAILABLE &&
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                ) {
                    InAppUpdateCheckResult.StartImmediate(
                        PlayInAppUpdateRequest(info = info, updateType = AppUpdateType.IMMEDIATE),
                    )
                } else {
                    InAppUpdateCheckResult.Unavailable
                }
            }

            availability == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> {
                InAppUpdateCheckResult.StartFlexible(
                    PlayInAppUpdateRequest(info = info, updateType = AppUpdateType.FLEXIBLE),
                )
            }

            else -> InAppUpdateCheckResult.NoUpdate
        }
    }

    override fun startUpdateFlow(
        request: InAppUpdateRequest,
        launcher: ActivityResultLauncher<IntentSenderRequest>,
    ): Boolean {
        val playRequest = request as? PlayInAppUpdateRequest ?: return false
        return runCatching {
            appUpdateManager.startUpdateFlowForResult(
                playRequest.info,
                launcher,
                AppUpdateOptions.newBuilder(playRequest.updateType).build(),
            )
        }.getOrDefault(false)
    }

    override suspend fun completeUpdate() {
        try {
            appUpdateManager.requestCompleteUpdate()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Play Core handles or reports install state; avoid crashing on transient binder errors.
        }
    }
}
