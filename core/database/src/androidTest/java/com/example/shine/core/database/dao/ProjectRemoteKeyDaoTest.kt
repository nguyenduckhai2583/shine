package com.example.shine.core.database.dao

import com.example.shine.core.database.entity.ProjectRemoteKeyEntity
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

internal class ProjectRemoteKeyDaoTest : DatabaseTest() {

    private val remoteKeyDao get() = db.projectRemoteKeyDao()

    @Test
    fun insertAll_insertsAndReplacesOnConflict() = runTest {
        val initial = ProjectRemoteKeyEntity(projectId = "p-1", prevKey = null, nextKey = 2)
        val updated = ProjectRemoteKeyEntity(projectId = "p-1", prevKey = 1, nextKey = 3)
        val second = ProjectRemoteKeyEntity(projectId = "p-2", prevKey = 1, nextKey = 3)

        remoteKeyDao.insertAll(listOf(initial, second))
        remoteKeyDao.insertAll(listOf(updated))

        assertEquals(updated, remoteKeyDao.getRemoteKeyByProjectId("p-1"))
        assertEquals(second, remoteKeyDao.getRemoteKeyByProjectId("p-2"))
    }

    @Test
    fun getRemoteKeyByProjectId_whenMissing_returnsNull() = runTest {
        assertNull(remoteKeyDao.getRemoteKeyByProjectId("missing"))
    }

    @Test
    fun clearRemoteKeys_removesAllKeys() = runTest {
        remoteKeyDao.insertAll(
            listOf(
                ProjectRemoteKeyEntity(projectId = "p-1", prevKey = null, nextKey = 2),
                ProjectRemoteKeyEntity(projectId = "p-2", prevKey = 1, nextKey = null),
            ),
        )

        remoteKeyDao.clearRemoteKeys()

        assertNull(remoteKeyDao.getRemoteKeyByProjectId("p-1"))
        assertNull(remoteKeyDao.getRemoteKeyByProjectId("p-2"))
    }
}
