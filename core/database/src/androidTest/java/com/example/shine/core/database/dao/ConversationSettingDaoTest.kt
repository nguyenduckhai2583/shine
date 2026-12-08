package com.example.shine.core.database.dao

import com.example.shine.core.database.entity.ConversationSettingEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class ConversationSettingDaoTest : DatabaseTest() {

    private val settingDao get() = db.conversationSettingDao()

    @Test
    fun upsertConversationSetting_insertsAndReplacesOnConflict() = runTest {
        settingDao.upsertConversationSetting(
            ConversationSettingEntity(conversationId = "c-1", isNotificationEnabled = true),
        )
        assertTrue(settingDao.observeConversationSetting("c-1").first()!!.isNotificationEnabled)

        settingDao.upsertConversationSetting(
            ConversationSettingEntity(conversationId = "c-1", isNotificationEnabled = false),
        )
        assertFalse(settingDao.getConversationSetting("c-1")!!.isNotificationEnabled)
    }

    @Test
    fun upsertConversationSettings_savesMultipleEntries() = runTest {
        val settings = listOf(
            ConversationSettingEntity(conversationId = "c-1", isNotificationEnabled = true),
            ConversationSettingEntity(conversationId = "dm-1", isNotificationEnabled = false),
        )

        settingDao.upsertConversationSettings(settings)

        assertEquals(settings[0], settingDao.getConversationSetting("c-1"))
        assertEquals(settings[1], settingDao.getConversationSetting("dm-1"))
    }

    @Test
    fun deleteConversationSetting_removesMatchingEntry() = runTest {
        settingDao.upsertConversationSetting(
            ConversationSettingEntity(conversationId = "c-1", isNotificationEnabled = true),
        )

        settingDao.deleteConversationSetting("c-1")

        assertNull(settingDao.getConversationSetting("c-1"))
        assertNull(settingDao.observeConversationSetting("c-1").first())
    }
}
