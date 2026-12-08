package com.example.shine.core.database.dao

import com.example.shine.core.database.entity.ChannelEntity
import com.example.shine.core.model.SyncStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal class ChannelDaoTest : DatabaseTest() {

    private val channelDao get() = db.channelDao()

    @Test
    fun observeChannels_filtersByWorkspaceAndOrdersByCreatedAtDesc() = runTest {
        channelDao.upsertChannels(
            listOf(
                ChannelEntity(
                    localId = "c1",
                    id = "c1",
                    workspaceId = "ws-1",
                    name = "Older",
                    createdAt = 100L,
                    lastActivityAt = 500L,
                ),
                ChannelEntity(
                    localId = "c2",
                    id = "c2",
                    workspaceId = "ws-1",
                    name = "Newer",
                    createdAt = 200L,
                    lastActivityAt = 300L,
                ),
                ChannelEntity(
                    localId = "c3",
                    id = "c3",
                    workspaceId = "ws-2",
                    name = "Other Workspace",
                    createdAt = 999L,
                    lastActivityAt = 999L,
                ),
            ),
        )

        val result = channelDao.observeChannels("ws-1").first()

        assertEquals(listOf("Newer", "Older"), result.map { it.name })
    }

    @Test
    fun getRecentChannels_excludesErrorStatusAndOrdersByLastActivityDesc() = runTest {
        channelDao.upsertChannels(
            listOf(
                ChannelEntity(
                    localId = "c1",
                    id = "c1",
                    workspaceId = "ws-1",
                    name = "Old Activity",
                    createdAt = 500L,
                    lastActivityAt = 100L,
                    syncStatus = SyncStatus.SYNCED,
                ),
                ChannelEntity(
                    localId = "c2",
                    id = "c2",
                    workspaceId = "ws-1",
                    name = "Recent Pending",
                    createdAt = 100L,
                    lastActivityAt = 900L,
                    syncStatus = SyncStatus.PENDING,
                ),
                ChannelEntity(
                    localId = "c3",
                    id = "c3",
                    workspaceId = "ws-1",
                    name = "Errored",
                    createdAt = 100L,
                    lastActivityAt = 1_000L,
                    syncStatus = SyncStatus.ERROR,
                ),
            ),
        )

        val recent = channelDao.getRecentChannels("ws-1", limit = 3)

        assertEquals(listOf("Recent Pending", "Old Activity"), recent.map { it.name })
    }

    @Test
    fun getChannel_matchesByEitherLocalIdOrServerId() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(
                localId = "local-1",
                id = "server-1",
                workspaceId = "ws-1",
                name = "general",
            ),
        )

        assertEquals("general", channelDao.getChannel("local-1")?.name)
        assertEquals("general", channelDao.getChannel("server-1")?.name)
        assertNull(channelDao.getChannel("missing"))
    }

    @Test
    fun markSyncedAndMarkSyncError_updateSyncMetadata() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(
                localId = "local-1",
                id = null,
                workspaceId = "ws-1",
                name = "draft",
                syncStatus = SyncStatus.PENDING,
                syncErrorMessage = "previous error",
            ),
        )

        channelDao.markSynced(localId = "local-1", serverId = "server-42")
        val synced = channelDao.getChannel("local-1")
        assertEquals("server-42", synced?.id)
        assertEquals(SyncStatus.SYNCED, synced?.syncStatus)
        assertNull(synced?.syncErrorMessage)

        channelDao.markSyncError(localId = "local-1", errorMessage = "Server rejected")
        val errored = channelDao.getChannel("local-1")
        assertEquals(SyncStatus.ERROR, errored?.syncStatus)
        assertEquals("Server rejected", errored?.syncErrorMessage)
    }

    @Test
    fun replaceSyncedChannels_replacesSyncedOnlyAndPreservesPendingAndError() = runTest {
        channelDao.upsertChannels(
            listOf(
                ChannelEntity(localId = "old-synced", id = "old-synced", workspaceId = "ws-1", name = "Old", syncStatus = SyncStatus.SYNCED),
                ChannelEntity(localId = "pending-1", id = null, workspaceId = "ws-1", name = "Pending", syncStatus = SyncStatus.PENDING),
                ChannelEntity(localId = "error-1", id = null, workspaceId = "ws-1", name = "Failed", syncStatus = SyncStatus.ERROR),
            ),
        )

        channelDao.replaceSyncedChannels(
            workspaceId = "ws-1",
            serverChannels = listOf(
                ChannelEntity(localId = "new-synced", id = "new-synced", workspaceId = "ws-1", name = "Fresh", syncStatus = SyncStatus.SYNCED),
            ),
        )

        val channels = channelDao.getChannels("ws-1")
        assertEquals(setOf("Fresh", "Pending", "Failed"), channels.map { it.name }.toSet())
    }

    @Test
    fun deleteChannel_removesByLocalOrServerId() = runTest {
        channelDao.upsertChannel(
            ChannelEntity(localId = "local-1", id = "server-1", workspaceId = "ws-1", name = "general"),
        )

        channelDao.deleteChannel("server-1")

        assertNull(channelDao.getChannel("local-1"))
    }
}
