package com.example.shine.core.database.dao

import androidx.paging.PagingSource
import com.example.shine.core.database.entity.ProjectEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class ProjectDaoTest : DatabaseTest() {

    private val projectDao get() = db.projectDao()

    @Test
    fun getProjectsPagingSource_loadsInsertedProjects() = runTest {
        val projects = listOf(
            ProjectEntity(id = "p1", name = "Shine Core", prefix = "SHN"),
            ProjectEntity(id = "p2", name = "Planix UI", prefix = "PLX"),
        )
        projectDao.insertProjects(projects)

        val result = projectDao.getProjectsPagingSource().load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 10,
                placeholdersEnabled = false,
            ),
        )

        assertTrue(result is PagingSource.LoadResult.Page)
        val page = result as PagingSource.LoadResult.Page
        assertEquals(projects, page.data)
    }

    @Test
    fun getProjectById_emitsMatchingProjectOrNull() = runTest {
        val project = ProjectEntity(id = "p1", name = "Shine Core")
        projectDao.insertProjects(listOf(project))

        assertEquals(project, projectDao.getProjectById("p1").first())
        assertNull(projectDao.getProjectById("missing").first())
    }

    @Test
    fun clearProjects_removesAllProjects() = runTest {
        projectDao.insertProjects(listOf(ProjectEntity(id = "p1", name = "Shine Core")))

        projectDao.clearProjects()

        val result = projectDao.getProjectsPagingSource().load(
            PagingSource.LoadParams.Refresh(
                key = null,
                loadSize = 10,
                placeholdersEnabled = false,
            ),
        ) as PagingSource.LoadResult.Page
        assertTrue(result.data.isEmpty())
    }
}
