package com.example.shine.core.testing.repository

import androidx.paging.PagingData
import com.example.shine.core.data.repository.PlanixRepository
import com.example.shine.core.model.Project
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

class FakePlanixRepository(
    initialProjects: List<Project> = emptyList(),
) : PlanixRepository {

    private val projectsFlow = MutableStateFlow(initialProjects)

    var lastSearchKey: String? = "UNSET"
        private set

    fun sendProjects(projects: List<Project>) {
        projectsFlow.value = projects
    }

    override fun getProjectsPagingFlow(searchKey: String?): Flow<PagingData<Project>> {
        lastSearchKey = searchKey
        return projectsFlow.map { projects ->
            val filtered = if (searchKey.isNullOrBlank()) {
                projects
            } else {
                projects.filter { it.name.contains(searchKey, ignoreCase = true) }
            }
            PagingData.from(filtered)
        }
    }

    override fun getProjectById(id: String): Flow<Project?> =
        projectsFlow.map { projects -> projects.find { it.id == id } }
}
