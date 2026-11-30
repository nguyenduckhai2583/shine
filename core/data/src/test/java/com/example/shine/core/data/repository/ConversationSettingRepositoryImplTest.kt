package com.example.shine.core.data.repository

import com.example.shine.core.data.testdoubles.FakeConversationSettingDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConversationSettingRepositoryImplTest {

    private val dao = FakeConversationSettingDao()
    private val repository = ConversationSettingRepositoryImpl(dao)

    @Test
    fun getConversationSettingFlow_whenAbsent_emitsNull() = runTest {
        assertNull(repository.getConversationSettingFlow("conv-1").first())
    }

    @Test
    fun setNotificationEnabled_persistsAndEmitsSetting() = runTest {
        val result = repository.setNotificationEnabled("conv-1", enabled = false)
        assertTrue(result.isSuccess)

        val setting = repository.getConversationSettingFlow("conv-1").first()
        assertEquals("conv-1", setting?.conversationId)
        assertFalse(setting!!.isNotificationEnabled)

        repository.setNotificationEnabled("conv-1", enabled = true)
        assertTrue(repository.getConversationSettingFlow("conv-1").first()!!.isNotificationEnabled)
    }
}
