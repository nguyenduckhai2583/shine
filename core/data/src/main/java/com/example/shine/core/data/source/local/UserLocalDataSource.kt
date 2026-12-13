package com.example.shine.core.data.source.local

import com.example.shine.core.database.dao.UserDao
import com.example.shine.core.database.entity.UserEntity
import com.example.shine.core.database.entity.toDomain
import com.example.shine.core.model.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserLocalDataSource @Inject constructor(
    private val userDao: UserDao,
) {
    fun observeUsers(): Flow<List<User>> = userDao.observeUsers().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun getUsers(): List<User> = userDao.getUsers().map { it.toDomain() }

    suspend fun getUser(id: String): User? = userDao.getUser(id)?.toDomain()

    suspend fun replaceUsers(users: List<UserEntity>) {
        userDao.replaceUsers(users)
    }

    suspend fun clear() {
        userDao.clear()
    }
}
