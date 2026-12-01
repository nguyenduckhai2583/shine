package com.example.shine.core.data.session

import com.example.shine.core.data.sync.ChannelSyncScheduler
import com.example.shine.core.data.testdoubles.FakeAlarmDao
import com.example.shine.core.data.testdoubles.FakeAlarmScheduler
import com.example.shine.core.data.testdoubles.FakeShineDatabase
import com.example.shine.core.database.entity.toEntity
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.SessionManager
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.datastore.testSessionManager
import com.example.shine.core.model.Session
import com.example.shine.core.testing.data.testAlarm
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify

@OptIn(ExperimentalCoroutinesApi::class)
class SessionCleanerTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var testScope: CoroutineScope
    private lateinit var sessionLocal: SessionLocalDataSource
    private lateinit var sessionManager: SessionManager
    private lateinit var database: FakeShineDatabase
    private lateinit var inMemoryDatabase: FakeShineDatabase
    private lateinit var alarmDao: FakeAlarmDao
    private lateinit var alarmScheduler: FakeAlarmScheduler
    private lateinit var channelSyncScheduler: ChannelSyncScheduler
    private lateinit var sessionCleaner: SessionCleaner

    @Before
    fun setUp() {
        testScope = CoroutineScope(testDispatcher)
        sessionLocal = testSessionLocalDataSource()
        sessionManager = testSessionManager(testScope, sessionLocalDataSource = sessionLocal)

        alarmDao = FakeAlarmDao()
        alarmScheduler = FakeAlarmScheduler()
        database = FakeShineDatabase(alarmDao = alarmDao)
        inMemoryDatabase = FakeShineDatabase()
        channelSyncScheduler = mock(ChannelSyncScheduler::class.java)

        sessionCleaner = SessionCleaner(
            sessionManager = sessionManager,
            database = database,
            inMemoryDatabase = inMemoryDatabase,
            channelSyncScheduler = channelSyncScheduler,
            alarmScheduler = alarmScheduler,
            scope = testScope,
            ioDispatcher = testDispatcher,
        )
    }

    @After
    fun tearDown() {
        testScope.cancel()
    }

    @Test
    fun initialSignIn_doesNotTriggerCleanup() = runTest(testDispatcher) {
        sessionCleaner.start()
        sessionLocal.save(Session(token = "token-1", workspaceId = "ws-1"))

        verify(channelSyncScheduler, never()).cancelSync()
        assertEquals(0, database.clearAllCount)
        assertEquals(0, inMemoryDatabase.clearAllCount)
    }

    @Test
    fun logout_triggersAutomaticCleanup() = runTest(testDispatcher) {
        alarmDao.upsertAlarm(testAlarm(id = "alarm-42").toEntity())
        sessionCleaner.start()
        sessionLocal.save(Session(token = "token-1", workspaceId = "ws-1"))

        sessionLocal.clear()

        verify(channelSyncScheduler).cancelSync()
        assertEquals(listOf("alarm-42"), alarmScheduler.cancelledAlarmIds)
        assertEquals(1, database.clearAllCount)
        assertEquals(1, inMemoryDatabase.clearAllCount)
    }

    @Test
    fun logoutFromSelectWorkspace_triggersAutomaticCleanup() = runTest(testDispatcher) {
        alarmDao.upsertAlarm(testAlarm(id = "alarm-42").toEntity())
        sessionCleaner.start()
        sessionLocal.save(Session(token = "token-1", workspaceId = null))

        sessionLocal.clear()

        verify(channelSyncScheduler).cancelSync()
        assertEquals(listOf("alarm-42"), alarmScheduler.cancelledAlarmIds)
        assertEquals(1, database.clearAllCount)
        assertEquals(1, inMemoryDatabase.clearAllCount)
    }
}
