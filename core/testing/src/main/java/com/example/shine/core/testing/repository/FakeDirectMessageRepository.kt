package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.DirectMessageRepository
import com.example.shine.core.model.DirectMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeDirectMessageRepository(
    initialDms: List<DirectMessage> = emptyList(),
) : DirectMessageRepository {

    private val dmsFlow = MutableStateFlow(initialDms)

    var nextError: Throwable? = null
    var getDmsCallCount: Int = 0
        private set

    fun sendDirectMessages(dms: List<DirectMessage>) {
        dmsFlow.value = dms
    }

    override fun getDirectMessagesFlow(): Flow<List<DirectMessage>> = dmsFlow

    override fun getDirectMessageFlow(id: String): Flow<DirectMessage?> =
        dmsFlow.map { dms -> dms.find { it.id == id } }

    override suspend fun getDirectMessages(): Result<Unit> {
        getDmsCallCount++
        return nextError?.let { Result.failure(it) } ?: Result.success(Unit)
    }

    override suspend fun getDirectMessage(id: String): Result<Unit> =
        nextError?.let { Result.failure(it) } ?: Result.success(Unit)

    override suspend fun getRecentDirectMessages(limit: Int): List<DirectMessage> {
        val sorted = dmsFlow.value.sortedByDescending { it.lastUpdatedAt }
        return if (limit > 0) sorted.take(limit) else sorted
    }

    override suspend fun onDirectMessageCreated(message: DirectMessage) {
        dmsFlow.update { it + message }
    }

    override suspend fun clear() {
        dmsFlow.value = emptyList()
    }
}
