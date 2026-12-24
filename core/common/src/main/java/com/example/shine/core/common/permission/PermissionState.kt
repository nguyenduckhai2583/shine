package com.example.shine.core.common.permission

import android.Manifest
import android.app.Activity
import android.app.NotificationManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.example.shine.core.common.util.NotificationConstants

enum class AppPermission(
    val manifestPermissions: List<String>,
    val requireAll: Boolean = true,
) {
    Camera(listOf(Manifest.permission.CAMERA)),
    RecordAudio(listOf(Manifest.permission.RECORD_AUDIO)),
    Video(listOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)),
    Location(
        manifestPermissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
        requireAll = false,
    ),
    PostNotifications(
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            listOf(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            emptyList()
        },
    ),
}

sealed interface PermissionStatus {
    data object Idle : PermissionStatus
    data object Granted : PermissionStatus
    data object Denied : PermissionStatus
    data object PermanentDenied : PermissionStatus
}

@Composable
fun rememberPermissionState(
    permission: AppPermission,
    onResult: (PermissionStatus) -> Unit = {},
): PermissionState {
    val activity = LocalContext.current.findActivity()
    val requested = rememberSaveable(permission) { mutableStateOf(false) }

    val state = remember(permission, activity) { PermissionState(permission, activity, requested) }
    val currentOnResult by rememberUpdatedState(onResult)

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        state.refresh()
        currentOnResult(state.status)
    }

    state.launch = {
        val perms = permission.manifestPermissions
        if (perms.isEmpty()) {
            state.refresh()
            currentOnResult(state.status)
        } else {
            launcher.launch(perms.toTypedArray())
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        state.refresh()
    }

    return state
}

@Stable
class PermissionState internal constructor(
    private val permission: AppPermission,
    private val activity: Activity,
    private val requestedState: MutableState<Boolean>,
) {
    var status: PermissionStatus by mutableStateOf(resolve())
        private set

    internal var launch: () -> Unit = {}

    fun request() {
        requestedState.value = true
        launch()
    }

    fun openSettings() = activity.openAppSettings()

    internal fun refresh() {
        status = resolve()
    }

    private fun resolve(): PermissionStatus {
        if (isGranted()) return PermissionStatus.Granted

        val shouldShowRationale = permission.manifestPermissions.any { perm ->
            ActivityCompat.shouldShowRequestPermissionRationale(activity, perm)
        }
        if (shouldShowRationale) return PermissionStatus.Denied
        if (requestedState.value) return PermissionStatus.PermanentDenied

        return PermissionStatus.Idle
    }

    private fun isGranted(): Boolean {
        val permissions = permission.manifestPermissions
        return permissions.isEmpty() || if (permission.requireAll) {
            permissions.all { perm ->
                ContextCompat.checkSelfPermission(activity, perm) == PackageManager.PERMISSION_GRANTED
            }
        } else {
            permissions.any { perm ->
                ContextCompat.checkSelfPermission(activity, perm) == PackageManager.PERMISSION_GRANTED
            }
        }
    }
}

fun Context.findActivity(): Activity {
    var context = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    error("Permissions must be requested within the context of an Activity")
}

fun Context.openAppSettings() {
    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", packageName, null)
        if (this@openAppSettings !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    startActivity(intent)
}

fun Context.openExactAlarmSettings() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
        data = Uri.fromParts("package", packageName, null)
        if (this@openExactAlarmSettings !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching {
        startActivity(intent)
    }.onFailure {
        openAppSettings()
    }
}

fun Context.canPostNotifications(): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return false
    }
    return NotificationManagerCompat.from(this).areNotificationsEnabled()
}

@ChecksSdkIntAtLeast(api = Build.VERSION_CODES.Q)
fun isBubblesSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

fun Context.isNotificationBubblesEnabled(): Boolean {
    if (!isBubblesSupported()) return false
    val notificationManager = getSystemService(NotificationManager::class.java)
    val appAllowsBubbles = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        notificationManager.bubblePreference != NotificationManager.BUBBLE_PREFERENCE_NONE
    } else {
        @Suppress("DEPRECATION")
        notificationManager.areBubblesAllowed()
    }
    val channel = notificationManager.getNotificationChannel(NotificationConstants.DEFAULT_CHANNEL_ID)
    val channelEnabled = (channel == null) || (channel.importance != NotificationManager.IMPORTANCE_NONE)
    return appAllowsBubbles && channelEnabled
}

fun Context.canShowNotificationBubbles(): Boolean = canPostNotifications() && isNotificationBubblesEnabled()

fun Context.openNotificationBubbleSettings() {
    val action = if (canPostNotifications() && isBubblesSupported()) {
        Settings.ACTION_APP_NOTIFICATION_BUBBLE_SETTINGS
    } else {
        Settings.ACTION_APP_NOTIFICATION_SETTINGS
    }
    val intent = Intent(action).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        if (this@openNotificationBubbleSettings !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    runCatching {
        startActivity(intent)
    }.onFailure {
        openAppSettings()
    }
}
