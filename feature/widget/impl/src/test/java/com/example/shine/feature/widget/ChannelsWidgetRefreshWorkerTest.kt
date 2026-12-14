package com.example.shine.feature.widget

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeChannelRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

class ChannelsWidgetRefreshWorkerTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager
    private lateinit var channelRepository: FakeChannelRepository
    private val context = mock(Context::class.java)
    private val workerParams = mock(WorkerParameters::class.java)

    @Before
    fun setUp() {
        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(sessionScope, sessionLocalDataSource = sessionLocal)
        channelRepository = FakeChannelRepository()
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    @Test
    fun doWork_unauthenticated_returnsSuccessWithoutFetchingChannels() = runTest {
        val worker = ChannelsWidgetRefreshWorker(context, workerParams, channelRepository, sessionManager)

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(0, channelRepository.getChannelsCallCount)
    }

    @Test
    fun doWork_authenticated_fetchesChannelsAndReturnsSuccess() = runTest {
        sessionLocal.save(testSession(token = "jwt", workspaceId = "ws-1"))
        val worker = ChannelsWidgetRefreshWorker(context, workerParams, channelRepository, sessionManager)

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(1, channelRepository.getChannelsCallCount)
    }

    @Test
    fun doWork_repositoryFailure_returnsRetry() = runTest {
        sessionLocal.save(testSession(token = "jwt", workspaceId = "ws-1"))
        channelRepository.nextError = RuntimeException("Network error")
        val worker = ChannelsWidgetRefreshWorker(context, workerParams, channelRepository, sessionManager)

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertEquals(1, channelRepository.getChannelsCallCount)
    }

    @Test
    fun doWork_repositoryFailure_maxAttemptsReached_returnsFailure() = runTest {
        sessionLocal.save(testSession(token = "jwt", workspaceId = "ws-1"))
        channelRepository.nextError = RuntimeException("Network error")
        `when`(workerParams.runAttemptCount).thenReturn(3)
        val worker = ChannelsWidgetRefreshWorker(context, workerParams, channelRepository, sessionManager)

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.failure(), result)
        assertEquals(1, channelRepository.getChannelsCallCount)
    }
}
