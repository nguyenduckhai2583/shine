package com.example.shine.core.database.dao

import com.example.shine.core.database.entity.UserEntity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

internal class UserDaoTest : DatabaseTest() {

    private val userDao get() = db.userDao()

    @Test
    fun upsertUsers_insertsAndReplacesOnConflict() = runTest {
        val alice = UserEntity(id = "u-1", email = "alice@example.com", firstName = "Alice")
        val aliceUpdated = alice.copy(firstName = "Alicia", lastName = "Smith")
        val bob = UserEntity(id = "u-2", email = "bob@example.com", firstName = "Bob")

        userDao.upsertUsers(listOf(alice, bob))
        userDao.upsertUsers(listOf(aliceUpdated))

        assertEquals(aliceUpdated, userDao.getUser("u-1"))
        assertEquals(setOf(aliceUpdated, bob), userDao.observeUsers().first().toSet())
    }

    @Test
    fun getUser_whenMissing_returnsNull() = runTest {
        assertNull(userDao.getUser("missing"))
    }

    @Test
    fun replaceUsers_clearsPreviousAndInsertsNew() = runTest {
        userDao.upsertUsers(listOf(UserEntity(id = "u-old", firstName = "Old")))

        val fresh = listOf(UserEntity(id = "u-new", firstName = "Fresh"))
        userDao.replaceUsers(fresh)

        assertEquals(fresh, userDao.getUsers())
    }

    @Test
    fun clear_removesAllUsers() = runTest {
        userDao.upsertUsers(listOf(UserEntity(id = "u-1", firstName = "Alice")))

        userDao.clear()

        assertTrue(userDao.getUsers().isEmpty())
    }
}
