package com.example.shine.core.data.sync

import android.content.Context
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FcmTokenSyncSchedulerTest {

    private lateinit var context: Context
    private lateinit var workManager: WorkManager
    private lateinit var scheduler: WorkManagerFcmTokenSyncScheduler

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        if (!WorkManager.isInitialized()) {
            WorkManager.initialize(context, Configuration.Builder().build())
        }
        workManager = WorkManager.getInstance(context)
        workManager.cancelAllWork().result.get()
        workManager.pruneWork().result.get()
        scheduler = WorkManagerFcmTokenSyncScheduler(context)
    }

    @Test
    fun scheduleTokenSync_whenTokenIsNullOrBlank_doesNotEnqueueWork() {
        scheduler.scheduleTokenSync(null)
        scheduler.scheduleTokenSync("   ")

        val infos = workManager.getWorkInfosForUniqueWork(SyncFcmTokenWorker.UNIQUE_WORK_NAME).get()
        assertTrue(infos.isEmpty())
    }

    @Test
    fun scheduleTokenSync_enqueuesUniqueWorkWithConnectedConstraint() {
        scheduler.scheduleTokenSync("fcm-token-123")

        val infos = workManager.getWorkInfosForUniqueWork(SyncFcmTokenWorker.UNIQUE_WORK_NAME).get()
        assertEquals(1, infos.size)
        val info = infos.single()
        assertEquals(WorkInfo.State.ENQUEUED, info.state)
        assertEquals(NetworkType.CONNECTED, info.constraints.requiredNetworkType)
    }

    @Test
    fun cancelSync_cancelsEnqueuedWork() {
        scheduler.scheduleTokenSync("fcm-token-123")
        scheduler.cancelSync()

        val infos = workManager.getWorkInfosForUniqueWork(SyncFcmTokenWorker.UNIQUE_WORK_NAME).get()
        assertTrue(infos.all { it.state == WorkInfo.State.CANCELLED })
    }
}
