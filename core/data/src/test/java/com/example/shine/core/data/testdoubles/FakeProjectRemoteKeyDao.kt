package com.example.shine.core.data.testdoubles

import com.example.shine.core.database.dao.ProjectRemoteKeyDao
import com.example.shine.core.database.entity.ProjectRemoteKeyEntity

class FakeProjectRemoteKeyDao : ProjectRemoteKeyDao {

    val remoteKeys = mutableMapOf<String, ProjectRemoteKeyEntity>()

    override suspend fun insertAll(remoteKeys: List<ProjectRemoteKeyEntity>) {
        remoteKeys.forEach { this.remoteKeys[it.projectId] = it }
    }

    override suspend fun getRemoteKeyByProjectId(projectId: String): ProjectRemoteKeyEntity? =
        remoteKeys[projectId]

    override suspend fun clearRemoteKeys() {
        remoteKeys.clear()
    }
}
