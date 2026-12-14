package com.example.shine.core.data.sync

import android.content.Context
import androidx.work.ListenableWorker
import androidx.work.WorkerParameters
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.data.R
import com.example.shine.core.data.testdoubles.FakeChannelDao
import com.example.shine.core.data.testdoubles.FakeChatApi
import com.example.shine.core.database.entity.ChannelEntity
import com.example.shine.core.model.SyncStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import java.io.IOException

class SyncChannelsWorkerTest {

    private lateinit var appContext: Context
    private lateinit var workerParams: WorkerParameters
    private lateinit var channelDao: FakeChannelDao
    private lateinit var chatApi: FakeChatApi

    @Before
    fun setUp() {
        appContext = mock(Context::class.java)
        `when`(appContext.getString(R.string.channel_create_failed)).thenReturn("Channel create failed")
        workerParams = mock(WorkerParameters::class.java)
        channelDao = FakeChannelDao()
        chatApi = FakeChatApi()
    }

    private fun createWorker(): SyncChannelsWorker = SyncChannelsWorker(
        appContext = appContext,
        workerParams = workerParams,
        channelDao = channelDao,
        chatApi = chatApi,
    )

    @Test
    fun doWork_noPendingChannels_returnsSuccess() = runTest {
        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
    }

    @Test
    fun doWork_pendingChannelSynced_marksSynced() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(
                localId = "local-1",
                workspaceId = "ws-1",
                name = "Engineering",
                syncStatus = SyncStatus.PENDING,
            ),
        )
        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        val createdOnServer = chatApi.channels.single()
        assertEquals("Engineering", createdOnServer.name)
        val synced = channelDao.getChannel("local-1")
        assertEquals(createdOnServer.id, synced?.id)
        assertEquals(SyncStatus.SYNCED, synced?.syncStatus)
    }

    @Test
    fun doWork_transientError_returnsRetryAndKeepsPending() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(
                localId = "local-1",
                workspaceId = "ws-1",
                name = "Engineering",
                syncStatus = SyncStatus.PENDING,
            ),
        )
        chatApi.nextError = IOException("Connection reset")

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertEquals(SyncStatus.PENDING, channelDao.getChannel("local-1")?.syncStatus)
    }

    @Test
    fun doWork_permanentError_marksSyncErrorAndReturnsSuccess() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(
                localId = "local-1",
                workspaceId = "ws-1",
                name = "Engineering",
                syncStatus = SyncStatus.PENDING,
            ),
        )
        chatApi.nextError = AppException(
            type = AppErrorEnum.BAD_REQUEST,
            errorMessage = "Invalid channel name",
            statusCode = 400,
        )

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        val errored = channelDao.getChannel("local-1")
        assertEquals(SyncStatus.ERROR, errored?.syncStatus)
        assertEquals("Invalid channel name", errored?.syncErrorMessage)
    }

    @Test
    fun doWork_rateLimitedError_returnsRetryAndKeepsPending() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(
                localId = "local-1",
                workspaceId = "ws-1",
                name = "Engineering",
                syncStatus = SyncStatus.PENDING,
            ),
        )
        chatApi.nextError = AppException(type = AppErrorEnum.BAD_REQUEST, statusCode = 429)

        val result = createWorker().doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
        assertEquals(SyncStatus.PENDING, channelDao.getChannel("local-1")?.syncStatus)
    }

    @Test
    fun doWork_cancellationException_rethrowsWithoutMarkingError() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(
                localId = "local-1",
                workspaceId = "ws-1",
                name = "Engineering",
                syncStatus = SyncStatus.PENDING,
            ),
        )
        chatApi.nextError = CancellationException("Worker cancelled")

        var caughtCancellation = false
        try {
            createWorker().doWork()
        } catch (_: CancellationException) {
            caughtCancellation = true
        }

        assertTrue(caughtCancellation)
        assertEquals(SyncStatus.PENDING, channelDao.getChannel("local-1")?.syncStatus)
    }
}
