package com.example.shine.core.data.testdoubles

import com.example.shine.core.database.dao.WorkspaceDao
import com.example.shine.core.database.entity.WorkspaceEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeWorkspaceDao : WorkspaceDao {

    private val workspacesFlow = MutableStateFlow<List<WorkspaceEntity>>(emptyList())

    override fun observeWorkspaces(): Flow<List<WorkspaceEntity>> = workspacesFlow

    override suspend fun getWorkspaces(): List<WorkspaceEntity> = workspacesFlow.value

    override suspend fun getWorkspace(id: String): WorkspaceEntity? =
        workspacesFlow.value.firstOrNull { it.id == id }

    override suspend fun upsertWorkspaces(workspaces: List<WorkspaceEntity>) {
        val incomingIds = workspaces.map { it.id }.toSet()
        workspacesFlow.update { current ->
            current.filterNot { it.id in incomingIds } + workspaces
        }
    }

    override suspend fun clear() {
        workspacesFlow.value = emptyList()
    }
}
