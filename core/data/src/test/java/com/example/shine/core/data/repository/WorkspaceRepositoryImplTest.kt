package com.example.shine.core.data.repository

import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.data.testdoubles.FakeWorkspaceApi
import com.example.shine.core.data.testdoubles.FakeWorkspaceDao
import com.example.shine.core.datastore.SessionLocalDataSource
import com.example.shine.core.datastore.testSessionLocalDataSource
import com.example.shine.core.model.Session
import com.example.shine.core.network.dto.FileDto
import com.example.shine.core.network.dto.WorkspaceDto
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WorkspaceRepositoryImplTest {

    private lateinit var local: SessionLocalDataSource
    private lateinit var workspaceDao: FakeWorkspaceDao
    private lateinit var workspaceApi: FakeWorkspaceApi
    private lateinit var repository: WorkspaceRepositoryImpl

    @Before
    fun setUp() {
        local = testSessionLocalDataSource()
        workspaceDao = FakeWorkspaceDao()
        workspaceApi = FakeWorkspaceApi()
        repository = WorkspaceRepositoryImpl(
            api = workspaceApi,
            local = local,
            workspaceDao = workspaceDao,
        )
    }

    @Test
    fun fetchWorkspaces_success_savesToDaoAndReturnsDomainModels() = runTest {
        workspaceApi.workspaces.add(
            WorkspaceDto(
                id = "ws-1",
                name = "Hodfords",
                isActive = true,
                subdomain = "hodfords",
                logo = FileDto(signedUrl = "https://example.com/logo.png"),
            ),
        )

        val result = repository.fetchWorkspaces().getOrThrow()
        assertEquals(1, result.size)
        assertEquals("ws-1", result[0].id)
        assertEquals("Hodfords", result[0].name)
        assertEquals("https://example.com/logo.png", result[0].logoUrl)

        val cached = repository.workspaces.first()
        assertEquals(1, cached.size)
        assertEquals("ws-1", cached[0].id)
    }

    @Test
    fun fetchWorkspaces_apiFails_emptyCache_returnsFailure() = runTest {
        workspaceApi.nextError = AppException(AppErrorEnum.NO_INTERNET)

        val result = repository.fetchWorkspaces()
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is AppException)
    }

    @Test
    fun selectWorkspace_updatesWorkspaceIdInLocalSession() = runTest {
        local.save(Session("token", null, null, null))

        repository.selectWorkspace("ws-99")

        val session = local.session.first()
        assertEquals("ws-99", session?.workspaceId)
    }

    @Test
    fun clear_emptiesWorkspacesFlow() = runTest {
        workspaceApi.workspaces.add(
            WorkspaceDto(id = "ws-1", name = "Test", isActive = true),
        )
        repository.fetchWorkspaces().getOrThrow()
        assertEquals(1, repository.workspaces.first().size)

        repository.clear()
        assertTrue(repository.workspaces.first().isEmpty())
    }
}
