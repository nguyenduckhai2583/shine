package com.example.shine.core.data.testdoubles

import com.example.shine.core.database.dao.DirectMessageDao
import com.example.shine.core.database.entity.DirectMessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeDirectMessageDao : DirectMessageDao {

    private val messagesFlow = MutableStateFlow<List<DirectMessageEntity>>(emptyList())

    override fun observeDirectMessages(): Flow<List<DirectMessageEntity>> =
        messagesFlow.map { list -> list.sortedByDescending { it.lastActivityAt ?: it.createdAt ?: 0L } }

    override fun observeDirectMessage(id: String): Flow<DirectMessageEntity?> =
        messagesFlow.map { list -> list.find { it.id == id } }

    override suspend fun getDirectMessages(limit: Int): List<DirectMessageEntity> {
        val sorted = messagesFlow.value.sortedByDescending { it.lastActivityAt ?: it.createdAt ?: 0L }
        return if (limit > 0) sorted.take(limit) else sorted
    }

    override suspend fun getDirectMessage(id: String): DirectMessageEntity? =
        messagesFlow.value.find { it.id == id }

    override suspend fun upsertDirectMessage(message: DirectMessageEntity) {
        messagesFlow.update { current ->
            current.filterNot { it.id == message.id } + message
        }
    }

    override suspend fun upsertDirectMessages(messages: List<DirectMessageEntity>) {
        val incomingIds = messages.map { it.id }.toSet()
        messagesFlow.update { current ->
            current.filterNot { it.id in incomingIds } + messages
        }
    }

    override suspend fun deleteDirectMessage(id: String) {
        messagesFlow.update { current -> current.filterNot { it.id == id } }
    }

    override suspend fun clearAll() {
        messagesFlow.value = emptyList()
    }
}
