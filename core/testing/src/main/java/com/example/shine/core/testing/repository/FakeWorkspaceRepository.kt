package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.WorkspaceRepository
import com.example.shine.core.model.Workspace
import com.example.shine.core.testing.data.testWorkspace
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeWorkspaceRepository(
    initialWorkspaces: List<Workspace> = listOf(
        testWorkspace(id = "ws-1", name = "Workspace 1"),
        testWorkspace(id = "ws-2", name = "Workspace 2"),
    ),
    initialSelectedId: String? = null,
) : WorkspaceRepository {

    private val workspacesFlow = MutableStateFlow(initialWorkspaces)
    private val _selectedWorkspaceId = MutableStateFlow(initialSelectedId)

    override val workspaces: Flow<List<Workspace>> = workspacesFlow
    val selectedWorkspaceId: StateFlow<String?> = _selectedWorkspaceId.asStateFlow()

    var nextError: Throwable? = null
    var onSelectWorkspace: ((String) -> Unit)? = null

    fun sendWorkspaces(workspaces: List<Workspace>) {
        workspacesFlow.value = workspaces
    }

    override suspend fun fetchWorkspaces(): Result<List<Workspace>> =
        nextError?.let { Result.failure(it) } ?: Result.success(workspacesFlow.value)

    override suspend fun selectWorkspace(workspaceId: String) {
        _selectedWorkspaceId.value = workspaceId
        onSelectWorkspace?.invoke(workspaceId)
    }

    override suspend fun clear() {
        workspacesFlow.value = emptyList()
        _selectedWorkspaceId.value = null
    }
}
