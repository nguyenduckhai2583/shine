package com.example.shine.core.session

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionPreloaderTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var appScope: CoroutineScope

    @Before
    fun setUp() {
        appScope = CoroutineScope(testDispatcher)
    }

    @After
    fun tearDown() {
        appScope.cancel()
    }

    @Test
    fun preloadIfNeeded_runsAwaitedTasksOnceAndAwaitsCompletion() = runTest(testDispatcher) {
        var calls = 0
        var receivedWorkspaceId: String? = null
        val task = object : SessionPreloadTask {
            override suspend fun preload(workspaceId: String) {
                calls++
                receivedWorkspaceId = workspaceId
            }
        }
        val preloader = DefaultSessionPreloader(tasks = setOf(task), scope = appScope)

        preloader.preloadIfNeeded("ws-1")
        preloader.preloadIfNeeded("ws-2")

        assertEquals(1, calls)
        assertEquals("ws-1", receivedWorkspaceId)
    }

    @Test
    fun preloadIfNeeded_doesNotAwaitFireAndForgetTasks() = runTest(testDispatcher) {
        val blocker = CompletableDeferred<Unit>()
        var fireAndForgetStarted = false
        var fireAndForgetCompleted = false
        var awaitedCompleted = false

        val fireAndForgetTask = object : SessionPreloadTask {
            override val awaitCompletion: Boolean = false
            override suspend fun preload(workspaceId: String) {
                fireAndForgetStarted = true
                blocker.await()
                fireAndForgetCompleted = true
            }
        }
        val awaitedTask = object : SessionPreloadTask {
            override suspend fun preload(workspaceId: String) {
                awaitedCompleted = true
            }
        }

        val preloader = DefaultSessionPreloader(
            tasks = setOf(fireAndForgetTask, awaitedTask),
            scope = appScope,
        )

        preloader.preloadIfNeeded("ws-1")

        assertTrue(awaitedCompleted)
        assertTrue(fireAndForgetStarted)
        assertFalse(fireAndForgetCompleted)

        blocker.complete(Unit)
        assertTrue(fireAndForgetCompleted)
    }

    @Test
    fun preloadIfNeeded_whenTaskFails_completesGracefullyWithoutCancellingSiblings() = runTest(testDispatcher) {
        var siblingRan = false
        val failingTask = object : SessionPreloadTask {
            override suspend fun preload(workspaceId: String) {
                throw RuntimeException("Network error")
            }
        }
        val siblingTask = object : SessionPreloadTask {
            override suspend fun preload(workspaceId: String) {
                siblingRan = true
            }
        }

        val preloader = DefaultSessionPreloader(
            tasks = setOf(failingTask, siblingTask),
            scope = appScope,
        )

        preloader.preloadIfNeeded("ws-1")

        assertTrue(siblingRan)
    }

    @Test
    fun reset_allowsPreloadingAgain() = runTest(testDispatcher) {
        var calls = 0
        val task = object : SessionPreloadTask {
            override suspend fun preload(workspaceId: String) {
                calls++
            }
        }
        val preloader = DefaultSessionPreloader(tasks = setOf(task), scope = appScope)

        preloader.preloadIfNeeded("ws-1")
        preloader.reset()
        preloader.preloadIfNeeded("ws-2")

        assertEquals(2, calls)
    }
}
