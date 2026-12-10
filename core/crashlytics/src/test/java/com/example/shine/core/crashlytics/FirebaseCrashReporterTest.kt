package com.example.shine.core.crashlytics

import com.google.firebase.crashlytics.FirebaseCrashlytics
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

class FirebaseCrashReporterTest {

    private lateinit var firebaseCrashlytics: FirebaseCrashlytics
    private lateinit var crashReporter: FirebaseCrashReporter

    @Before
    fun setUp() {
        firebaseCrashlytics = mock(FirebaseCrashlytics::class.java)
        crashReporter = FirebaseCrashReporter { firebaseCrashlytics }
    }

    @Test
    fun setUserId_forwardsNonNullId() {
        crashReporter.setUserId("user-42")

        verify(firebaseCrashlytics).setUserId("user-42")
    }

    @Test
    fun setUserId_forwardsEmptyString_whenNull() {
        crashReporter.setUserId(null)

        verify(firebaseCrashlytics).setUserId("")
    }

    @Test
    fun setCustomKey_forwardsStringAndBooleanValues() {
        crashReporter.setCustomKey("app_env", "dev")
        crashReporter.setCustomKey("is_syncing", value = true)

        verify(firebaseCrashlytics).setCustomKey("app_env", "dev")
        verify(firebaseCrashlytics).setCustomKey("is_syncing", true)
    }

    @Test
    fun log_forwardsMessage() {
        crashReporter.log("sync started")

        verify(firebaseCrashlytics).log("sync started")
    }

    @Test
    fun recordException_forwardsThrowable() {
        val error = IllegalStateException("boom")

        crashReporter.recordException(error)

        verify(firebaseCrashlytics).recordException(error)
    }
}
