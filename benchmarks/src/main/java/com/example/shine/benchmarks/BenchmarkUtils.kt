package com.example.shine.benchmarks

import android.os.Build
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.BySelector
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.UiObject2
import androidx.test.uiautomator.Until

const val PACKAGE_NAME: String = BuildConfig.TARGET_PACKAGE_NAME

/**
 * Grants runtime notification permission if the system dialog is displayed on Android 13+.
 */
fun MacrobenchmarkScope.allowNotifications() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val allowButton = device.wait(
            Until.findObject(By.res("com.android.permissioncontroller:id/permission_allow_button")),
            1_500L,
        )
        allowButton?.click()
    }
}

/**
 * Waits until [selector] is found or returns null after [timeout] ms.
 */
fun UiDevice.waitAndFindObject(selector: BySelector, timeout: Long = 5_000L): UiObject2? =
    wait(Until.findObject(selector), timeout)

/**
 * Flings [element] down and back up, following Now in Android's `flingElementDownUp` pattern.
 */
fun UiDevice.flingElementDownUp(element: UiObject2) {
    element.setGestureMargin(displayWidth / 5)
    element.fling(Direction.DOWN)
    waitForIdle()
    element.fling(Direction.UP)
    waitForIdle()
}

/**
 * If the app starts on SignIn and test credentials were passed via instrumentation args
 * (`benchmark.email` and `benchmark.password`), signs in so authenticated flows can run.
 */
fun MacrobenchmarkScope.signInIfNeeded() {
    device.waitAndFindObject(By.res("sign_in_screen"), 2_000L) ?: return
    val args = InstrumentationRegistry.getArguments()
    val email = args.getString("benchmark.email").orEmpty()
    val password = args.getString("benchmark.password").orEmpty()
    if (email.isBlank() || password.isBlank()) return

    device.waitAndFindObject(By.res("sign_in_email"))?.text = email
    device.waitAndFindObject(By.res("sign_in_password"))?.text = password
    device.waitAndFindObject(By.res("sign_in_button"))?.click()
    device.wait(Until.hasObject(By.res("workspace_list_screen")), 5_000L)
}

/**
 * If the app is on the Select Workspace screen (`AuthState.SelectWorkspace`), selects the first
 * workspace and taps Continue to reach Home.
 */
fun MacrobenchmarkScope.selectWorkspaceIfNeeded() {
    device.waitAndFindObject(By.res("workspace_list_screen"), 2_000L) ?: return
    val firstWorkspace = device.waitAndFindObject(By.res("workspace_item"), 5_000L) ?: return
    firstWorkspace.click()
    device.waitForIdle()
    device.waitAndFindObject(By.res("workspace_continue_button"))?.click()
    device.wait(Until.hasObject(By.res("home_tab_channels")), 10_000L)
}
