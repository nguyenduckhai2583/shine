package com.example.shine.core.data.testdoubles

import com.example.shine.core.network.PlanixApi
import com.example.shine.core.network.dto.PaginationResponse
import com.example.shine.core.network.dto.ProjectDto

class FakePlanixApi : PlanixApi {
    val projects = mutableListOf<ProjectDto>()
    var nextError: Throwable? = null

    var lastRequestedPage: Int? = null
        private set

    override suspend fun getProjectsPagination(
        key: String?,
        page: Int?,
        perPage: Int?,
    ): PaginationResponse<ProjectDto> {
        lastRequestedPage = page
        nextError?.let { throw it }

        val filtered = if (key.isNullOrBlank()) {
            projects
        } else {
            projects.filter { it.name.orEmpty().contains(key, ignoreCase = true) }
        }
        val currentPage = (page ?: 1).coerceAtLeast(1)
        val size = (perPage ?: filtered.size).coerceAtLeast(1)
        val total = filtered.size
        val lastPage = if (total == 0) 0 else (total + size - 1) / size
        val fromIndex = ((currentPage - 1) * size).coerceAtMost(total)
        val toIndex = (fromIndex + size).coerceAtMost(total)

        return PaginationResponse(
            items = filtered.subList(fromIndex, toIndex).toList(),
            total = total,
            lastPage = lastPage,
            perPage = size,
            currentPage = currentPage,
        )
    }
}
