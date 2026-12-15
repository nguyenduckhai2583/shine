package com.example.shine.benchmarks.home

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import com.example.shine.benchmarks.flingElementDownUp
import com.example.shine.benchmarks.waitAndFindObject

/**
 * Waits until the Home navigation bar is visible.
 */
fun MacrobenchmarkScope.homeWaitForContent() {
    device.wait(Until.hasObject(By.res("home_tab_channels")), 5_000L)
}

/**
 * Switches across all Home tabs (Channels -> DMs -> Settings -> Channels).
 */
fun MacrobenchmarkScope.homeNavigateTabs() {
    device.waitAndFindObject(By.res("home_tab_dms"))?.click()
    device.waitForIdle()

    device.waitAndFindObject(By.res("home_tab_settings"))?.click()
    device.waitForIdle()

    device.waitAndFindObject(By.res("home_tab_channels"))?.click()
    device.waitForIdle()
}

/**
 * Scrolls the Channels list and opens the first channel detail screen if items are present.
 */
fun MacrobenchmarkScope.channelsScrollAndOpenFirstDetail() {
    device.waitAndFindObject(By.res("home_tab_channels"))?.click()
    device.waitForIdle()

    val firstChannel = device.waitAndFindObject(By.res("channel_item"), 5_000L) ?: return
    val channelsList = device.waitAndFindObject(By.res("channels_list")) ?: return
    device.flingElementDownUp(channelsList)

    device.waitAndFindObject(By.res("channel_item"), 2_000L)?.click() ?: firstChannel.click()
    device.waitAndFindObject(By.res("channel_detail_content"), 3_000L)
    device.pressBack()
    device.waitForIdle()
}

/**
 * Switches to DMs, scrolls the DM list, and opens the first DM detail screen if items are present.
 */
fun MacrobenchmarkScope.dmsScrollAndOpenFirstDetail() {
    device.waitAndFindObject(By.res("home_tab_dms"))?.click()
    device.waitForIdle()

    device.waitAndFindObject(By.res("dm_item"), 5_000L) ?: return
    val dmsList = device.waitAndFindObject(By.res("dms_list")) ?: return
    device.flingElementDownUp(dmsList)

    device.waitAndFindObject(By.res("dm_item"), 2_000L)?.click()
    device.waitAndFindObject(By.res("dm_detail_content"), 3_000L)
    device.pressBack()
    device.waitForIdle()
}
