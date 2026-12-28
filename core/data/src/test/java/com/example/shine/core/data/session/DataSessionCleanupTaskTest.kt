package com.example.shine.core.data.session

import androidx.datastore.preferences.core.emptyPreferences
import com.example.shine.core.data.testdoubles.FakeAlarmDao
import com.example.shine.core.data.testdoubles.FakeAlarmScheduler
import com.example.shine.core.data.testdoubles.FakeChannelSyncScheduler
import com.example.shine.core.data.testdoubles.FakeFcmTokenSyncScheduler
import com.example.shine.core.data.testdoubles.FakeShineDatabase
import com.example.shine.core.database.entity.toEntity
import com.example.shine.core.datastore.InMemoryDataStore
import com.example.shine.core.datastore.UserPreferencesDataSource
import com.example.shine.core.testing.data.testAlarm
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    private lateinit var userPreferences: UserPreferencesDataSource
    private lateinit var task: DataSessionCleanupTask

    @Before
    fun setUp() {
        alarmDao = FakeAlarmDao()
        alarmScheduler = FakeAlarmScheduler()
        database = FakeShineDatabase(alarmDao = alarmDao)
        inMemoryDatabase = FakeShineDatabase()
        channelSyncScheduler = FakeChannelSyncScheduler()
        fcmTokenSyncScheduler = FakeFcmTokenSyncScheduler()
        userPreferences = UserPreferencesDataSource(InMemoryDataStore(emptyPreferences()))

        task = DataSessionCleanupTask(
            database = database,
            inMemoryDatabase = inMemoryDatabase,
            channelSyncScheduler = channelSyncScheduler,
            fcmTokenSyncScheduler = fcmTokenSyncScheduler,
            alarmScheduler = alarmScheduler,
            userPreferences = userPreferences,
        )
    }

    @Test
    fun cleanUp_cancelsSyncAndAlarmsAndClearsDatabasesAndResetsDmLock() = runTest {
        alarmDao.upsertAlarm(testAlarm(id = "alarm-42").toEntity())
        userPreferences.setDmLockEnabled(true)

        task.cleanUp()

        assertTrue(channelSyncScheduler.isSyncCancelled)
        assertTrue(fcmTokenSyncScheduler.isSyncCancelled)
        assertEquals(listOf("alarm-42"), alarmScheduler.cancelledAlarmIds)
        assertEquals(1, database.clearAllCount)
        assertEquals(1, inMemoryDatabase.clearAllCount)
        assertFalse(userPreferences.isDmLockEnabled.first())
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
