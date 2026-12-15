package com.example.shine.benchmarks.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.shine.benchmarks.PACKAGE_NAME
import com.example.shine.benchmarks.allowNotifications
import com.example.shine.benchmarks.home.channelsScrollAndOpenFirstDetail
import com.example.shine.benchmarks.home.dmsScrollAndOpenFirstDetail
import com.example.shine.benchmarks.home.homeNavigateTabs
import com.example.shine.benchmarks.home.homeWaitForContent
import com.example.shine.benchmarks.selectWorkspaceIfNeeded
import com.example.shine.benchmarks.signInIfNeeded
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Generates a Baseline Profile for Shine covering startup, Home tab navigation,
 * Channels/DMs list scrolling, and conversation detail transitions.
 *
 * Run via:
 * `./gradlew :app:generateDevReleaseBaselineProfile` (or `generateProdReleaseBaselineProfile`).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generate() {
        baselineProfileRule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            allowNotifications()
            signInIfNeeded()
            selectWorkspaceIfNeeded()
            homeWaitForContent()
            homeNavigateTabs()
            channelsScrollAndOpenFirstDetail()
            dmsScrollAndOpenFirstDetail()
        }
    }
}
