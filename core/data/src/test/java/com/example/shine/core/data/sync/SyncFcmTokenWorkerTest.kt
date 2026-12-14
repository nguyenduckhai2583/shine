package com.example.shine.core.data.sync

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.session.SessionManager
import com.example.shine.core.session.testSessionManager
import com.example.shine.core.testing.data.testSession
import com.example.shine.core.testing.repository.FakeNotificationRepository
import com.example.shine.core.testing.rules.MainDispatcherRule
import com.example.shine.core.testing.util.FakeCrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.io.IOException

class SyncFcmTokenWorkerTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var appContext: Context
    private lateinit var workerParams: WorkerParameters
    private lateinit var sessionScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager
    private lateinit var notificationRepository: FakeNotificationRepository
    private lateinit var crashReporter: FakeCrashReporter

    @Before
    fun setUp() {
        appContext = mock(Context::class.java)
        workerParams = mock(WorkerParameters::class.java)
        `when`(workerParams.inputData).thenReturn(workDataOf(SyncFcmTokenWorker.KEY_TOKEN to "fcm-token-1"))

        sessionScope = CoroutineScope(mainDispatcherRule.testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(sessionScope, sessionLocalDataSource = sessionLocal)
        notificationRepository = FakeNotificationRepository()
        crashReporter = FakeCrashReporter()
    }

    @After
    fun tearDown() {
        sessionScope.cancel()
    }

    private fun createWorker(): SyncFcmTokenWorker = SyncFcmTokenWorker(
        appContext = appContext,
        workerParams = workerParams,
        notificationRepository = notificationRepository,
        sessionManager = sessionManager,
        crashReporter = crashReporter,
    )

    @Test
    fun doWork_whenTokenMissing_returnsFailure() = runTest {
        `when`(workerParams.inputData).thenReturn(workDataOf())

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.failure(), result)
        assertTrue(notificationRepository.registeredTokens.isEmpty())
    }

    @Test
    fun doWork_whenSignedOut_returnsSuccessWithoutCallingRepository() = runTest {
        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertTrue(notificationRepository.registeredTokens.isEmpty())
    }

    @Test
    fun doWork_whenSignedInAndUploadSucceeds_returnsSuccess() = runTest {
        sessionLocal.save(testSession())

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        assertEquals(listOf<String?>("fcm-token-1"), notificationRepository.registeredTokens)
        assertTrue(crashReporter.recordedExceptions.isEmpty())
    }

    @Test
    fun doWork_whenTransientNetworkError_returnsRetry() = runTest {
        sessionLocal.save(testSession())
        notificationRepository.nextRegisterResult = Result.failure(IOException("Timeout"))

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertTrue(crashReporter.recordedExceptions.isEmpty())
    }

    @Test
    fun doWork_whenServerError_returnsRetry() = runTest {
        sessionLocal.save(testSession())
        notificationRepository.nextRegisterResult = Result.failure(
            AppException(AppErrorEnum.SERVER, errorMessage = "503"),
        )

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertTrue(crashReporter.recordedExceptions.isEmpty())
    }

    @Test
    fun doWork_whenPermanentError_recordsCrashAndReturnsFailure() = runTest {
        sessionLocal.save(testSession())
        val error = AppException(AppErrorEnum.BAD_REQUEST, errorMessage = "Bad request", statusCode = 400)
        notificationRepository.nextRegisterResult = Result.failure(error)

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.failure(), result)
        assertEquals(listOf(error), crashReporter.recordedExceptions)
    }

    @Test
    fun doWork_whenTimeoutError_returnsRetry() = runTest {
        sessionLocal.save(testSession())
        notificationRepository.nextRegisterResult = Result.failure(AppException(AppErrorEnum.TIMEOUT))

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertTrue(crashReporter.recordedExceptions.isEmpty())
    }
}
