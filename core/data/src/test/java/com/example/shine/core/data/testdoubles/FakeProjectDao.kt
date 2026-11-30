package com.example.shine.core.data.testdoubles

import androidx.paging.PagingSource
import com.example.shine.core.database.dao.ProjectDao
import com.example.shine.core.database.entity.ProjectEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

class FakeProjectDao : ProjectDao {

    private val projectsFlow = MutableStateFlow<List<ProjectEntity>>(emptyList())

    val projects: List<ProjectEntity>
        get() = projectsFlow.value

    override suspend fun insertProjects(projects: List<ProjectEntity>) {
        val incomingIds = projects.map { it.id }.toSet()
        projectsFlow.update { current ->
            current.filterNot { it.id in incomingIds } + projects
        }
    }

    override fun getProjectsPagingSource(): PagingSource<Int, ProjectEntity> =
        error("PagingSource is not used in JVM unit tests")

    override fun getProjectById(id: String): Flow<ProjectEntity?> =
        projectsFlow.map { list -> list.find { it.id == id } }

    override suspend fun clearProjects() {
        projectsFlow.value = emptyList()
    }
}
