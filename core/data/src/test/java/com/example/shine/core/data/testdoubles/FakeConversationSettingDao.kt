package com.example.shine.core.data.testdoubles

import com.example.shine.core.database.dao.ConversationSettingDao
import com.example.shine.core.database.entity.ConversationSettingEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeConversationSettingDao : ConversationSettingDao {

    private val settingsFlow = MutableStateFlow<Map<String, ConversationSettingEntity>>(emptyMap())

    override fun observeConversationSetting(conversationId: String): Flow<ConversationSettingEntity?> =
        settingsFlow.map { it[conversationId] }

    override suspend fun getConversationSetting(conversationId: String): ConversationSettingEntity? =
        settingsFlow.value[conversationId]

    override suspend fun upsertConversationSetting(setting: ConversationSettingEntity) {
        settingsFlow.update { it + (setting.conversationId to setting) }
    }

    override suspend fun upsertConversationSettings(settings: List<ConversationSettingEntity>) {
        settingsFlow.update { current ->
            current + settings.associateBy { it.conversationId }
        }
    }

    override suspend fun deleteConversationSetting(conversationId: String) {
        settingsFlow.update { it - conversationId }
    }
}
