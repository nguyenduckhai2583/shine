package com.example.shine.crashlytics

import com.example.shine.BuildConfig
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.data.testUser
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeAnalyticsTracker
import com.example.shine.core.testing.util.FakeCrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test

class CrashlyticsStartupTaskTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager
    private lateinit var crashReporter: FakeCrashReporter
    private lateinit var analyticsTracker: FakeAnalyticsTracker
    private lateinit var startupTask: CrashlyticsStartupTask

    @Before
    fun setUp() {
        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(sessionScope, sessionLocalDataSource = sessionLocal)
        crashReporter = FakeCrashReporter()
        analyticsTracker = FakeAnalyticsTracker()
        startupTask = CrashlyticsStartupTask(
            crashReporter = crashReporter,
            analyticsTracker = analyticsTracker,
            sessionManager = sessionManager,
            scope = sessionScope,
        )
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    @Test
    fun start_setsEnvironmentCustomKeys() = runTest {
        startupTask.start()

        assertEquals(BuildConfig.APP_ENV, crashReporter.customKeys[CrashlyticsStartupTask.KEY_APP_ENV])
        assertEquals(BuildConfig.BUILD_TYPE, crashReporter.customKeys[CrashlyticsStartupTask.KEY_BUILD_TYPE])
        assertNull(crashReporter.userId)
        assertEquals("", crashReporter.customKeys[CrashlyticsStartupTask.KEY_WORKSPACE_ID])
    }

    @Test
    fun start_syncsUserIdAndWorkspaceId_whenSessionChanges() = runTest {
        startupTask.start()

        val activeSession = testSession(
            user = testUser(id = "user-42"),
            workspaceId = "ws-99",
        )
        sessionLocal.save(activeSession)
        assertEquals("user-42", crashReporter.userId)
        assertEquals("user-42", analyticsTracker.userId)
        assertEquals("ws-99", crashReporter.customKeys[CrashlyticsStartupTask.KEY_WORKSPACE_ID])

        sessionLocal.clear()
        assertNull(crashReporter.userId)
        assertNull(analyticsTracker.userId)
        assertEquals("", crashReporter.customKeys[CrashlyticsStartupTask.KEY_WORKSPACE_ID])
    }
}
