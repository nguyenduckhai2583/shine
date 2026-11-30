package com.example.shine.core.data.testdoubles

import com.example.shine.core.network.WorkspaceApi
import com.example.shine.core.network.dto.WorkspaceDto

class FakeWorkspaceApi : WorkspaceApi {
    val workspaces = mutableListOf<WorkspaceDto>()
    var nextError: Throwable? = null

    override suspend fun getWorkspaces(): List<WorkspaceDto> {
        nextError?.let { throw it }
        return workspaces.toList()
    }
}
