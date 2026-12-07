package com.example.shine.core.session

import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.Session
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionCleanerTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var testScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager

    @Before
    fun setUp() {
        testScope = CoroutineScope(testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(testScope, sessionLocalDataSource = sessionLocal)
    }

    @After
    fun tearDown() {
        testScope.cancel()
    }

    @Test
    fun initialSignIn_doesNotTriggerCleanup() = runTest(testDispatcher) {
        var cleanCalls = 0
        val cleaner = SessionCleaner(
            sessionManager = sessionManager,
            cleanupTasks = setOf(SessionCleanupTask { cleanCalls++ }),
            scope = testScope,
            ioDispatcher = testDispatcher,
        )

        cleaner.start()
        sessionLocal.save(Session(token = "token-1", workspaceId = "ws-1"))

        assertEquals(0, cleanCalls)
    }

    @Test
    fun logout_triggersAllCleanupTasks() = runTest(testDispatcher) {
        var task1Calls = 0
        var task2Calls = 0
        val cleaner = SessionCleaner(
            sessionManager = sessionManager,
            cleanupTasks = setOf(
                SessionCleanupTask { task1Calls++ },
                SessionCleanupTask { task2Calls++ },
            ),
            scope = testScope,
            ioDispatcher = testDispatcher,
        )

        cleaner.start()
        sessionLocal.save(Session(token = "token-1", workspaceId = "ws-1"))
        sessionLocal.clear()

        assertEquals(1, task1Calls)
        assertEquals(1, task2Calls)
    }

    @Test
    fun logoutFromSelectWorkspace_triggersAllCleanupTasks() = runTest(testDispatcher) {
        var cleanCalls = 0
        val cleaner = SessionCleaner(
            sessionManager = sessionManager,
            cleanupTasks = setOf(SessionCleanupTask { cleanCalls++ }),
            scope = testScope,
            ioDispatcher = testDispatcher,
        )

        cleaner.start()
        sessionLocal.save(Session(token = "token-1", workspaceId = null))
        sessionLocal.clear()

        assertEquals(1, cleanCalls)
    }

    @Test
    fun failingCleanupTask_doesNotBlockOtherTasks() = runTest(testDispatcher) {
        var otherTaskCalls = 0
        val cleaner = SessionCleaner(
            sessionManager = sessionManager,
            cleanupTasks = setOf(
                SessionCleanupTask { throw RuntimeException("Cleanup error") },
                SessionCleanupTask { otherTaskCalls++ },
            ),
            scope = testScope,
            ioDispatcher = testDispatcher,
        )

        cleaner.start()
        sessionLocal.save(Session(token = "token-1", workspaceId = "ws-1"))
        sessionLocal.clear()

        assertEquals(1, otherTaskCalls)
    }
}
