package com.example.shine.core.data.repository

import com.example.shine.core.data.testdoubles.FakePlanixApi
import com.example.shine.core.data.testdoubles.FakeProjectDao
import com.example.shine.core.data.testdoubles.FakeShineDatabase
import com.example.shine.core.database.entity.ProjectEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class PlanixRepositoryImplTest {

    private val api = FakePlanixApi()
    private val projectDao = FakeProjectDao()
    private val database = FakeShineDatabase(projectDao = projectDao)
    private val repository = PlanixRepositoryImpl(api, database)

    @Test
    fun getProjectsPagingFlow_returnsFlow() = runTest {
        val pagingFlow = repository.getProjectsPagingFlow()
        assertNotNull(pagingFlow)
    }

    @Test
    fun getProjectById_returnsProjectFromDao() = runTest {
        projectDao.insertProjects(
            listOf(
                ProjectEntity(
                    id = "proj-1",
                    name = "Project Alpha",
                    prefix = "PA",
                    status = "ACTIVE",
                    logoUrl = null,
                    leaderName = "Alice",
                ),
            ),
        )

        val project = repository.getProjectById("proj-1").first()
        assertEquals("Project Alpha", project?.name)
        assertEquals("proj-1", project?.id)
        assertNull(repository.getProjectById("proj-missing").first())
    }
}
