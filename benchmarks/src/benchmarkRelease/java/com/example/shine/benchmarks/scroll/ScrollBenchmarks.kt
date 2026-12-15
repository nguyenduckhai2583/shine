package com.example.shine.benchmarks.scroll

import androidx.benchmark.macro.CompilationMode
import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import com.example.shine.benchmarks.PACKAGE_NAME
import com.example.shine.benchmarks.allowNotifications
import com.example.shine.benchmarks.flingElementDownUp
import com.example.shine.benchmarks.home.homeWaitForContent
import com.example.shine.benchmarks.selectWorkspaceIfNeeded
import com.example.shine.benchmarks.signInIfNeeded
import com.example.shine.benchmarks.waitAndFindObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Measures UI frame timing and scroll jank on primary list screens.
 */
@RunWith(AndroidJUnit4::class)
class ScrollBenchmarks {

    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    @Test
    fun scrollChannelsList() = benchmarkRule.measureRepeated(
        packageName = PACKAGE_NAME,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            allowNotifications()
            signInIfNeeded()
            selectWorkspaceIfNeeded()
            homeWaitForContent()
            device.waitAndFindObject(By.res("home_tab_channels"))?.click()
            device.waitAndFindObject(By.res("channel_item"), 5_000L)
        },
    ) {
        val list = device.waitAndFindObject(By.res("channels_list")) ?: return@measureRepeated
        device.flingElementDownUp(list)
    }

    @Test
    fun scrollDmsList() = benchmarkRule.measureRepeated(
        packageName = PACKAGE_NAME,
        metrics = listOf(FrameTimingMetric()),
        compilationMode = CompilationMode.Partial(),
        iterations = 5,
        startupMode = StartupMode.WARM,
        setupBlock = {
            pressHome()
            startActivityAndWait()
            allowNotifications()
            signInIfNeeded()
            selectWorkspaceIfNeeded()
            homeWaitForContent()
            device.waitAndFindObject(By.res("home_tab_dms"))?.click()
            device.waitAndFindObject(By.res("dm_item"), 5_000L)
        },
    ) {
        val list = device.waitAndFindObject(By.res("dms_list")) ?: return@measureRepeated
        device.flingElementDownUp(list)
    }
}
