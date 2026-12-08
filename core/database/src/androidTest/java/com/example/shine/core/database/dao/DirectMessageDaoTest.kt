package com.example.shine.core.database.dao

import com.example.shine.core.database.entity.DirectMessageEntity
import com.example.shine.core.model.ConversationType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal class DirectMessageDaoTest : DatabaseTest() {

    private val dmDao get() = db.directMessageDao()

    @Test
    fun observeDirectMessages_ordersByCoalesceLastActivityOrCreatedAtDesc() = runTest {
        dmDao.upsertDirectMessages(
            listOf(
                DirectMessageEntity(id = "d1", name = "Old", type = ConversationType.DIRECT, createdAt = 100L, lastActivityAt = null),
                DirectMessageEntity(id = "d2", name = "Newest", type = ConversationType.GROUP, createdAt = 50L, lastActivityAt = 900L),
                DirectMessageEntity(id = "d3", name = "CreatedSecond", type = ConversationType.DIRECT, createdAt = 400L, lastActivityAt = null),
            ),
        )

        val dms = dmDao.observeDirectMessages().first()

        assertEquals(listOf("Newest", "CreatedSecond", "Old"), dms.map { it.name })
    }

    @Test
    fun getDirectMessages_withLimit_returnsTopRecentEntries() = runTest {
        dmDao.upsertDirectMessages(
            listOf(
                DirectMessageEntity(id = "d1", name = "First", lastActivityAt = 300L),
                DirectMessageEntity(id = "d2", name = "Second", lastActivityAt = 200L),
                DirectMessageEntity(id = "d3", name = "Third", lastActivityAt = 100L),
            ),
        )

        val limited = dmDao.getDirectMessages(limit = 2)

        assertEquals(listOf("First", "Second"), limited.map { it.name })
    }

    @Test
    fun replaceDirectMessages_clearsPreviousAndInsertsNew() = runTest {
        dmDao.upsertDirectMessage(DirectMessageEntity(id = "old", name = "Old DM"))

        dmDao.replaceDirectMessages(listOf(DirectMessageEntity(id = "new", name = "New DM")))

        val all = dmDao.getDirectMessages()
        assertEquals(listOf("New DM"), all.map { it.name })
    }

    @Test
    fun deleteDirectMessage_removesMatchingEntry() = runTest {
        dmDao.upsertDirectMessage(DirectMessageEntity(id = "d1", name = "Alice"))

        dmDao.deleteDirectMessage("d1")

        assertNull(dmDao.getDirectMessage("d1"))
    }
}
