package com.example.shine.core.data.session

import com.example.shine.core.data.testdoubles.FakeAlarmDao
import com.example.shine.core.data.testdoubles.FakeAlarmScheduler
import com.example.shine.core.data.testdoubles.FakeChannelSyncScheduler
import com.example.shine.core.data.testdoubles.FakeFcmTokenSyncScheduler
import com.example.shine.core.data.testdoubles.FakeShineDatabase
import com.example.shine.core.database.entity.toEntity
import com.example.shine.core.testing.data.testAlarm
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DataSessionCleanupTaskTest {

    private lateinit var alarmDao: FakeAlarmDao
    private lateinit var alarmScheduler: FakeAlarmScheduler
    private lateinit var database: FakeShineDatabase
    private lateinit var inMemoryDatabase: FakeShineDatabase
    private lateinit var channelSyncScheduler: FakeChannelSyncScheduler
    private lateinit var fcmTokenSyncScheduler: FakeFcmTokenSyncScheduler
    private lateinit var task: DataSessionCleanupTask

    @Before
    fun setUp() {
        alarmDao = FakeAlarmDao()
        alarmScheduler = FakeAlarmScheduler()
        database = FakeShineDatabase(alarmDao = alarmDao)
        inMemoryDatabase = FakeShineDatabase()
        channelSyncScheduler = FakeChannelSyncScheduler()
        fcmTokenSyncScheduler = FakeFcmTokenSyncScheduler()

        task = DataSessionCleanupTask(
            database = database,
            inMemoryDatabase = inMemoryDatabase,
            channelSyncScheduler = channelSyncScheduler,
            fcmTokenSyncScheduler = fcmTokenSyncScheduler,
            alarmScheduler = alarmScheduler,
        )
    }

    @Test
    fun cleanUp_cancelsSyncAndAlarmsAndClearsDatabases() = runTest {
        alarmDao.upsertAlarm(testAlarm(id = "alarm-42").toEntity())

        task.cleanUp()

        assertTrue(channelSyncScheduler.isSyncCancelled)
        assertTrue(fcmTokenSyncScheduler.isSyncCancelled)
        assertEquals(listOf("alarm-42"), alarmScheduler.cancelledAlarmIds)
        assertEquals(1, database.clearAllCount)
        assertEquals(1, inMemoryDatabase.clearAllCount)
    }

    @Test
    fun cleanUp_stillClearsDatabases_whenAlarmCancelThrows() = runTest {
        alarmDao.upsertAlarm(testAlarm(id = "alarm-42").toEntity())
        alarmScheduler.cancelError = IllegalStateException("boom")

        task.cleanUp()

        assertEquals(1, database.clearAllCount)
        assertEquals(1, inMemoryDatabase.clearAllCount)
    }
}
