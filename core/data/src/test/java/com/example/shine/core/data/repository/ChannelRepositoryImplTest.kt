package com.example.shine.core.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.data.testdoubles.FakeChannelDao
import com.example.shine.core.data.testdoubles.FakeChannelSyncScheduler
import com.example.shine.core.data.testdoubles.FakeChatApi
import com.example.shine.core.database.entity.ChannelEntity
import com.example.shine.core.datastore.UserPreferencesDataSource
import com.example.shine.core.model.SyncStatus
import com.example.shine.core.network.dto.ChannelDto
import com.example.shine.core.testing.data.testChannel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ChannelRepositoryImplTest {

    private lateinit var api: FakeChatApi
    private lateinit var dao: FakeChannelDao
    private lateinit var syncScheduler: FakeChannelSyncScheduler
    private lateinit var userPreferencesDataSource: UserPreferencesDataSource
    private lateinit var repository: ChannelRepositoryImpl

    @Before
    fun setUp() {
        api = FakeChatApi()
        dao = FakeChannelDao()
        syncScheduler = FakeChannelSyncScheduler()
        val fakeDataStore = object : DataStore<Preferences> {
            override val data = MutableStateFlow(emptyPreferences())
            override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
                data.updateAndGet { transform(it) }
        }
        userPreferencesDataSource = UserPreferencesDataSource(fakeDataStore)
        repository = ChannelRepositoryImpl(
            api = api,
            channelDao = dao,
            channelSyncScheduler = syncScheduler,
            userPreferencesDataSource = userPreferencesDataSource,
        )
    }

    @Test
    fun getChannels_whenApiSucceeds_savesChannelsToDao() = runTest {
        api.channels.add(ChannelDto(id = "c1", name = "General"))

        val result = repository.getChannels("ws-1")
        assertTrue(result.isSuccess)

        val daoChannels = dao.getChannels("ws-1")
        assertEquals(1, daoChannels.size)
        assertEquals("c1", daoChannels[0].id)
        assertEquals("General", daoChannels[0].name)
        assertEquals("ws-1", daoChannels[0].workspaceId)
    }

    @Test
    fun getChannels_whenApiFails_returnsFailure() = runTest {
        api.nextError = AppException(AppErrorEnum.SERVER, "Server error")

        val result = repository.getChannels("ws-1")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppException)
    }

    @Test
    fun getChannel_whenApiSucceeds_savesChannelToDao() = runTest {
        api.channels.add(ChannelDto(id = "c1", name = "General Channel"))

        val result = repository.getChannel("c1", "ws-1")
        assertTrue(result.isSuccess)

        val daoChannel = dao.getChannel("c1")
        assertEquals("c1", daoChannel?.id)
        assertEquals("General Channel", daoChannel?.name)
        assertEquals("ws-1", daoChannel?.workspaceId)
    }

    @Test
    fun getChannel_whenApiFails_returnsFailure() = runTest {
        api.nextError = AppException(AppErrorEnum.SERVER, "Server error")

        val result = repository.getChannel("c1", "ws-1")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppException)
    }

    @Test
    fun createChannel_savesPendingLocallyAndSchedulesImmediateSync() = runTest {
        val result = repository.createChannel("New Channel", "ws-1")
        assertTrue(result.isSuccess)

        val daoChannels = dao.getChannels("ws-1")
        assertEquals(1, daoChannels.size)
        assertEquals("New Channel", daoChannels[0].name)
        assertEquals(SyncStatus.PENDING, daoChannels[0].syncStatus)
        assertTrue(syncScheduler.isImmediateSyncScheduled)
    }

    @Test
    fun deleteChannel_removesChannelFromDao() = runTest {
        dao.upsertChannel(ChannelEntity(localId = "c1", id = "c1", workspaceId = "ws-1", name = "General"))

        val result = repository.deleteChannel("c1")
        assertTrue(result.isSuccess)
        assertNull(dao.getChannel("c1"))
    }

    @Test
    fun realtimeChannelCreated_upsertsChannelToDao() = runTest {
        val channel = testChannel(id = "c-realtime", name = "Realtime")

        repository.onChannelCreated(channel, "ws-1")

        val saved = dao.getChannel("c-realtime")
        assertEquals("c-realtime", saved?.id)
        assertEquals("Realtime", saved?.name)
        assertEquals("ws-1", saved?.workspaceId)
    }

    @Test
    fun getChannelsFlow_emitsChannelsFromDao() = runTest {
        val entity = ChannelEntity(localId = "c1", id = "c1", workspaceId = "ws-1", name = "Flow Channel")
        dao.upsertChannel(entity)

        val emitted = repository.getChannelsFlow("ws-1").first()
        assertEquals(1, emitted.size)
        assertEquals("Flow Channel", emitted[0].name)
    }

    @Test
    fun getChannelFlow_emitsMatchingChannelFromDao() = runTest {
        val entity = ChannelEntity(localId = "c1", id = "c1", workspaceId = "ws-1", name = "Single Channel")
        dao.upsertChannel(entity)

        val emitted = repository.getChannelFlow("c1").first()
        assertEquals("Single Channel", emitted?.name)
    }

    @Test
    fun getRecentChannels_returnsLatestChannelsWithinLimit() = runTest {
        dao.upsertChannel(ChannelEntity(localId = "c1", workspaceId = "ws-1", name = "Old", lastActivityAt = 1000L))
        dao.upsertChannel(ChannelEntity(localId = "c2", workspaceId = "ws-1", name = "Medium", lastActivityAt = 2000L))
        dao.upsertChannel(ChannelEntity(localId = "c3", workspaceId = "ws-1", name = "Newest", lastActivityAt = 3000L))
        dao.upsertChannel(ChannelEntity(localId = "c4", workspaceId = "ws-1", name = "Older", lastActivityAt = 500L))

        val recent = repository.getRecentChannels("ws-1", limit = 3)
        assertEquals(3, recent.size)
        assertEquals("Newest", recent[0].name)
        assertEquals("Medium", recent[1].name)
        assertEquals("Old", recent[2].name)
    }

    @Test
    fun getRecentChannels_excludesErrorSyncStatus() = runTest {
        dao.upsertChannel(
            ChannelEntity(
                localId = "c1",
                workspaceId = "ws-1",
                name = "Valid",
                createdAt = 1000L,
                syncStatus = SyncStatus.SYNCED,
            ),
        )
        dao.upsertChannel(
            ChannelEntity(
                localId = "c2",
                workspaceId = "ws-1",
                name = "Errored",
                createdAt = 2000L,
                syncStatus = SyncStatus.ERROR,
            ),
        )

        val recent = repository.getRecentChannels("ws-1", limit = 3)
        assertEquals(1, recent.size)
        assertEquals("Valid", recent[0].name)
    }

    @Test
    fun recordRecentChannel_deduplicatesAndCapsToFive() = runTest {
        listOf("c1", "c2", "c3", "c4", "c5", "c6", "c2").forEach { id ->
            repository.recordRecentChannel("ws-1", id)
        }

        assertEquals(
            listOf("c2", "c6", "c5", "c4", "c3"),
            repository.recentChannelIdsFlow("ws-1").first(),
        )
        assertTrue(repository.recentChannelIdsFlow("ws-2").first().isEmpty())
    }

    @Test
    fun clear_clearsDaoAndCancelsSync() = runTest {
        dao.upsertChannel(ChannelEntity(localId = "c1", id = "c1", workspaceId = "ws-1", name = "Test"))
        repository.recordRecentChannel("ws-1", "c1")

        repository.clear()

        assertTrue(dao.getChannels("ws-1").isEmpty())
        assertTrue(repository.recentChannelIdsFlow("ws-1").first().isEmpty())
        assertTrue(syncScheduler.isSyncCancelled)
    }
}
