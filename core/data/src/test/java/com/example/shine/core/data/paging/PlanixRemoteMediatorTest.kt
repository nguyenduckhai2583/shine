package com.example.shine.core.data.paging

import androidx.paging.ExperimentalPagingApi
import androidx.paging.LoadType
import androidx.paging.PagingConfig
import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.paging.RemoteMediator
import com.example.shine.core.common.error.AppErrorEnum
import com.example.shine.core.common.error.AppException
import com.example.shine.core.data.testdoubles.FakePlanixApi
import com.example.shine.core.data.testdoubles.FakeProjectDao
import com.example.shine.core.data.testdoubles.FakeProjectRemoteKeyDao
import com.example.shine.core.data.testdoubles.FakeShineDatabase
import com.example.shine.core.database.entity.ProjectEntity
import com.example.shine.core.database.entity.ProjectRemoteKeyEntity
import com.example.shine.core.network.dto.ProjectDto
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalPagingApi::class)
class PlanixRemoteMediatorTest {

    private val api = FakePlanixApi()
    private val projectDao = FakeProjectDao()
    private val remoteKeyDao = FakeProjectRemoteKeyDao()
    private val database = FakeShineDatabase(
        projectDao = projectDao,
        projectRemoteKeyDao = remoteKeyDao,
    )

    private val config = PagingConfig(pageSize = 2, initialLoadSize = 2, enablePlaceholders = false)

    @Test
    fun initialize_returnsLaunchInitialRefresh() = runTest {
        val mediator = PlanixRemoteMediator(api, database)
        val action = mediator.initialize()
        assertEquals(RemoteMediator.InitializeAction.LAUNCH_INITIAL_REFRESH, action)
    }

    @Test
    fun load_refresh_success_clearsOldDataAndInsertsNewData() = runTest {
        projectDao.insertProjects(listOf(ProjectEntity(id = "old-1", name = "Old Project")))
        remoteKeyDao.remoteKeys["old-1"] = ProjectRemoteKeyEntity("old-1", null, null)

        api.projects.addAll(
            listOf(
                ProjectDto(id = "p1", name = "Project 1"),
                ProjectDto(id = "p2", name = "Project 2"),
                ProjectDto(id = "p3", name = "Project 3"),
            ),
        )

        val mediator = PlanixRemoteMediator(api, database)
        val state = PagingState<Int, ProjectEntity>(
            pages = emptyList(),
            anchorPosition = null,
            config = config,
            leadingPlaceholderCount = 0,
        )

        val result = mediator.load(LoadType.REFRESH, state)

        assertTrue(result is RemoteMediator.MediatorResult.Success)
        val success = result as RemoteMediator.MediatorResult.Success
        assertFalse(success.endOfPaginationReached)

        assertEquals(2, projectDao.projects.size)
        assertEquals("p1", projectDao.projects[0].id)
        assertEquals("p2", projectDao.projects[1].id)

        val key1 = remoteKeyDao.remoteKeys["p1"]
        assertNull(key1?.prevKey)
        assertEquals(2, key1?.nextKey)
    }

    @Test
    fun load_refresh_success_endOfPaginationReached() = runTest {
        api.projects.add(ProjectDto(id = "p1", name = "Project 1"))

        val mediator = PlanixRemoteMediator(api, database)
        val state = PagingState<Int, ProjectEntity>(
            pages = emptyList(),
            anchorPosition = null,
            config = config,
            leadingPlaceholderCount = 0,
        )

        val result = mediator.load(LoadType.REFRESH, state)

        assertTrue(result is RemoteMediator.MediatorResult.Success)
        val success = result as RemoteMediator.MediatorResult.Success
        assertTrue(success.endOfPaginationReached)

        val key = remoteKeyDao.remoteKeys["p1"]
        assertNull(key?.prevKey)
        assertNull(key?.nextKey)
    }

    @Test
    fun load_append_success_fetchesNextPage() = runTest {
        val page1 = listOf(
            ProjectEntity(id = "p1", name = "Project 1"),
            ProjectEntity(id = "p2", name = "Project 2"),
        )
        projectDao.insertProjects(page1)
        remoteKeyDao.remoteKeys["p2"] = ProjectRemoteKeyEntity(
            projectId = "p2",
            prevKey = null,
            nextKey = 2,
        )

        api.projects.addAll(
            listOf(
                ProjectDto(id = "p1", name = "Project 1"),
                ProjectDto(id = "p2", name = "Project 2"),
                ProjectDto(id = "p3", name = "Project 3"),
            ),
        )

        val mediator = PlanixRemoteMediator(api, database)
        val state = PagingState(
            pages = listOf(
                PagingSource.LoadResult.Page(
                    data = page1,
                    prevKey = null,
                    nextKey = 2,
                ),
            ),
            anchorPosition = 1,
            config = config,
            leadingPlaceholderCount = 0,
        )

        val result = mediator.load(LoadType.APPEND, state)

        assertTrue(result is RemoteMediator.MediatorResult.Success)
        val success = result as RemoteMediator.MediatorResult.Success
        assertTrue(success.endOfPaginationReached)
        assertEquals(2, api.lastRequestedPage)
        assertEquals(3, projectDao.projects.size)
        assertEquals("p3", projectDao.projects.last().id)
    }

    @Test
    fun load_append_whenEndOfPaginationReached_doesNotCallApi() = runTest {
        val lastItem = ProjectEntity(id = "p1", name = "Project 1")
        projectDao.insertProjects(listOf(lastItem))
        remoteKeyDao.remoteKeys["p1"] = ProjectRemoteKeyEntity(
            projectId = "p1",
            prevKey = null,
            nextKey = null,
        )

        val mediator = PlanixRemoteMediator(api, database)
        val state = PagingState<Int, ProjectEntity>(
            pages = listOf(
                PagingSource.LoadResult.Page(
                    data = listOf(lastItem),
                    prevKey = null,
                    nextKey = null,
                ),
            ),
            anchorPosition = 0,
            config = config,
            leadingPlaceholderCount = 0,
        )

        val result = mediator.load(LoadType.APPEND, state)

        assertTrue(result is RemoteMediator.MediatorResult.Success)
        val success = result as RemoteMediator.MediatorResult.Success
        assertTrue(success.endOfPaginationReached)
        assertNull(api.lastRequestedPage)
    }

    @Test
    fun load_prepend_atBeginning_doesNotCallApi() = runTest {
        val firstItem = ProjectEntity(id = "p1", name = "Project 1")
        projectDao.insertProjects(listOf(firstItem))
        remoteKeyDao.remoteKeys["p1"] = ProjectRemoteKeyEntity(
            projectId = "p1",
            prevKey = null,
            nextKey = 2,
        )

        val mediator = PlanixRemoteMediator(api, database)
        val state = PagingState(
            pages = listOf(
                PagingSource.LoadResult.Page(
                    data = listOf(firstItem),
                    prevKey = null,
                    nextKey = 2,
                ),
            ),
            anchorPosition = 0,
            config = config,
            leadingPlaceholderCount = 0,
        )

        val result = mediator.load(LoadType.PREPEND, state)

        assertTrue(result is RemoteMediator.MediatorResult.Success)
        val success = result as RemoteMediator.MediatorResult.Success
        assertTrue(success.endOfPaginationReached)
        assertNull(api.lastRequestedPage)
    }

    @Test
    fun load_apiError_returnsMediatorResultError() = runTest {
        api.nextError = AppException(AppErrorEnum.NO_INTERNET)

        val mediator = PlanixRemoteMediator(api, database)
        val state = PagingState<Int, ProjectEntity>(
            pages = emptyList(),
            anchorPosition = null,
            config = config,
            leadingPlaceholderCount = 0,
        )

        val result = mediator.load(LoadType.REFRESH, state)

        assertTrue(result is RemoteMediator.MediatorResult.Error)
        val error = result as RemoteMediator.MediatorResult.Error
        assertTrue(error.throwable is AppException)
        assertEquals(AppErrorEnum.NO_INTERNET, (error.throwable as AppException).type)
    }
}
