package com.example.shine.core.database.dao

import com.example.shine.core.database.entity.WorkspaceEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class WorkspaceDaoTest : DatabaseTest() {

    private val workspaceDao get() = db.workspaceDao()

    @Test
    fun upsertWorkspaces_insertsAndReplacesOnConflict() = runTest {
        val initial = WorkspaceEntity(id = "ws-1", name = "Shine Dev", subdomain = "dev")
        val updated = WorkspaceEntity(id = "ws-1", name = "Shine Prod", subdomain = "prod")
        val second = WorkspaceEntity(id = "ws-2", name = "Acme", isActive = false)

        workspaceDao.upsertWorkspaces(listOf(initial, second))
        workspaceDao.upsertWorkspaces(listOf(updated))

        assertEquals(updated, workspaceDao.getWorkspace("ws-1"))
        assertEquals(setOf(updated, second), workspaceDao.observeWorkspaces().first().toSet())
    }

    @Test
    fun getWorkspace_whenMissing_returnsNull() = runTest {
        assertNull(workspaceDao.getWorkspace("missing"))
    }

    @Test
    fun replaceWorkspaces_clearsPreviousAndInsertsNew() = runTest {
        workspaceDao.upsertWorkspaces(listOf(WorkspaceEntity(id = "ws-old", name = "Old")))

        val fresh = listOf(WorkspaceEntity(id = "ws-new", name = "Fresh"))
        workspaceDao.replaceWorkspaces(fresh)

        assertEquals(fresh, workspaceDao.getWorkspaces())
    }

    @Test
    fun clear_removesAllWorkspaces() = runTest {
        workspaceDao.upsertWorkspaces(listOf(WorkspaceEntity(id = "ws-1", name = "Shine")))

        workspaceDao.clear()

        assertTrue(workspaceDao.getWorkspaces().isEmpty())
    }
}
