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
 * Generates Startup and Baseline Profiles for Shine:
 * - [generateStartup] captures only the cold startup path into both `startup-prof.txt` (for R8 DEX
 *   layout optimization) and `baseline-prof.txt`.
 * - [generateUserJourneys] captures post-startup journeys (tabs, Channels/DMs scrolling, detail
 *   transitions) into `baseline-prof.txt` only.
 *
 * Run via:
 * `./gradlew :app:generateDevReleaseBaselineProfile` (or `generateProdReleaseBaselineProfile`).
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val baselineProfileRule = BaselineProfileRule()

    @Test
    fun generateStartup() {
        baselineProfileRule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = true,
        ) {
            pressHome()
            startActivityAndWait()
            allowNotifications()
            homeWaitForContent()
        }
    }

    @Test
    fun generateUserJourneys() {
        baselineProfileRule.collect(
            packageName = PACKAGE_NAME,
            includeInStartupProfile = false,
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
