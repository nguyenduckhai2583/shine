package com.example.shine.core.data.repository

import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.mapper.toEntity
import com.example.shine.core.data.source.local.UserLocalDataSource
import com.example.shine.core.database.dao.DirectMessageDao
import com.example.shine.core.database.entity.toDomain
import com.example.shine.core.database.entity.toEntity
import com.example.shine.core.session.SessionManager
import com.example.shine.core.model.DirectMessage
import com.example.shine.core.network.ChatApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DirectMessageRepositoryImpl @Inject constructor(
    private val chatApi: ChatApi,
    private val userLocalDataSource: UserLocalDataSource,
    private val sessionManager: SessionManager,
    private val directMessageDao: DirectMessageDao,
) : DirectMessageRepository {

    override suspend fun getDirectMessages(): Result<Unit> = suspendRunCatching {
        val currentUserId = sessionManager.currentUserId()
        val chatUsersMap = userLocalDataSource.getUsers().associate { user ->
            val name = listOfNotNull(user.firstName, user.lastName)
                .joinToString(" ")
                .trim()
                .ifEmpty { user.email.orEmpty() }
            user.id to name
        }

        val rawDms = chatApi.getDirectMessages()
        val dmEntities = rawDms
            .map { it.toEntity(currentUserId, chatUsersMap) }
            .sortedByDescending { it.lastActivityAt ?: it.createdAt ?: 0L }

        directMessageDao.replaceDirectMessages(dmEntities)
    }

    override suspend fun getDirectMessage(id: String): Result<Unit> = suspendRunCatching {
        getDirectMessages().getOrThrow()
    }

    override suspend fun getRecentDirectMessages(limit: Int): List<DirectMessage> =
        directMessageDao.getDirectMessages(limit).map { it.toDomain() }

    override fun getDirectMessagesFlow(): Flow<List<DirectMessage>> =
        directMessageDao.observeDirectMessages().map { entities ->
            entities.map { it.toDomain() }
        }

    override fun getDirectMessageFlow(id: String): Flow<DirectMessage?> =
        directMessageDao.observeDirectMessage(id).map { it?.toDomain() }

    override suspend fun onDirectMessageCreated(message: DirectMessage) {
        directMessageDao.upsertDirectMessage(message.toEntity())
    }

    override suspend fun clear() {
        directMessageDao.clearAll()
    }
}
