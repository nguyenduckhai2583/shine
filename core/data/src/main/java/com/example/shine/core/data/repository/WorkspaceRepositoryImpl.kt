package com.example.shine.core.data.repository

import com.example.shine.core.common.util.suspendRunCatching
import com.example.shine.core.data.mapper.toEntity
import com.example.shine.core.database.dao.WorkspaceDao
import com.example.shine.core.database.entity.toDomain
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.model.Workspace
import com.example.shine.core.network.WorkspaceApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkspaceRepositoryImpl @Inject constructor(
    private val api: WorkspaceApi,
    private val local: SessionLocalDataSource,
    private val workspaceDao: WorkspaceDao,
) : WorkspaceRepository {

    override val workspaces: Flow<List<Workspace>> = workspaceDao.observeWorkspaces()
        .map { entities -> entities.map { it.toDomain() } }

    override suspend fun fetchWorkspaces(): Result<List<Workspace>> = suspendRunCatching {
        try {
            val entities = api.getWorkspaces().map { it.toEntity() }
            workspaceDao.replaceWorkspaces(entities)
            entities.map { it.toDomain() }
        } catch (e: Exception) {
            val localWorkspaces = workspaceDao.getWorkspaces().map { it.toDomain() }
            localWorkspaces.ifEmpty { throw e }
        }
    }

    override suspend fun selectWorkspace(workspaceId: String) {
        local.setWorkspaceId(workspaceId)
    }

    override suspend fun clear() {
        workspaceDao.clear()
    }
}
