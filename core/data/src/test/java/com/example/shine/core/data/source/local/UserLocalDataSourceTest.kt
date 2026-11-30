package com.example.shine.core.data.source.local

import com.example.shine.core.data.testdoubles.FakeUserDao
import com.example.shine.core.database.entity.UserEntity
import com.example.shine.core.model.User
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UserLocalDataSourceTest {

    private val userDao = FakeUserDao()
    private val dataSource = UserLocalDataSource(userDao)

    @Test
    fun observeUsers_mapsEntitiesToDomain() = runTest {
        userDao.upsertUsers(
            listOf(
                UserEntity(id = "1", email = "test1@test.com", firstName = "A", lastName = "B"),
                UserEntity(id = "2", email = "test2@test.com", firstName = "C", lastName = "D"),
            ),
        )

        val result = dataSource.observeUsers().first()
        assertEquals(2, result.size)
        assertEquals("1", result[0].id)
        assertEquals("2", result[1].id)
    }

    @Test
    fun getUsers_mapsEntitiesToDomain() = runTest {
        userDao.upsertUsers(listOf(UserEntity(id = "1", email = "test1@test.com")))

        val result = dataSource.getUsers()
        assertEquals(1, result.size)
        assertEquals("1", result[0].id)
    }

    @Test
    fun getUser_found_returnsDomain() = runTest {
        userDao.upsertUsers(listOf(UserEntity(id = "1", email = "test1@test.com")))

        val result = dataSource.getUser("1")
        assertEquals("1", result?.id)
        assertEquals("test1@test.com", result?.email)
    }

    @Test
    fun getUser_notFound_returnsNull() = runTest {
        val result = dataSource.getUser("unknown")
        assertNull(result)
    }

    @Test
    fun replaceUsers_replacesExistingUsersInDao() = runTest {
        userDao.upsertUsers(listOf(UserEntity(id = "old", email = "old@test.com")))

        dataSource.replaceUsers(listOf(User(id = "1", email = "u1@test.com")))

        val saved = userDao.getUsers()
        assertEquals(1, saved.size)
        assertEquals("1", saved[0].id)
    }

    @Test
    fun upsertUsers_insertsAndUpdatesInDao() = runTest {
        dataSource.upsertUsers(listOf(User(id = "1", email = "u1@test.com")))
        dataSource.upsertUsers(listOf(User(id = "2", email = "u2@test.com")))

        assertEquals(2, userDao.getUsers().size)
    }

    @Test
    fun clear_emptiesDao() = runTest {
        userDao.upsertUsers(listOf(UserEntity(id = "1", email = "u1@test.com")))

        dataSource.clear()

        assertTrue(userDao.getUsers().isEmpty())
    }
}
