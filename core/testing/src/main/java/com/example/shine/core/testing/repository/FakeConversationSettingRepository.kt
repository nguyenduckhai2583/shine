package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.ConversationSettingRepository
import com.example.shine.core.model.ConversationSetting
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeConversationSettingRepository(
    initialSettings: List<ConversationSetting> = emptyList(),
) : ConversationSettingRepository {

    private val settingsFlow = MutableStateFlow(
        initialSettings.associateBy { it.conversationId },
    )

    var nextError: Throwable? = null

    fun sendSetting(setting: ConversationSetting) {
        settingsFlow.update { it + (setting.conversationId to setting) }
    }

    override fun getConversationSettingFlow(conversationId: String): Flow<ConversationSetting?> =
        settingsFlow.map { it[conversationId] }

    override suspend fun setNotificationEnabled(conversationId: String, enabled: Boolean): Result<Unit> {
        nextError?.let { return Result.failure(it) }
        sendSetting(ConversationSetting(conversationId = conversationId, isNotificationEnabled = enabled))
        return Result.success(Unit)
    }
}
