package com.example.shine.core.data.testdoubles

import com.example.shine.core.database.dao.UserDao
import com.example.shine.core.database.entity.UserEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

class FakeUserDao : UserDao {

    private val usersFlow = MutableStateFlow<List<UserEntity>>(emptyList())

    override fun observeUsers(): Flow<List<UserEntity>> = usersFlow

    override suspend fun getUsers(): List<UserEntity> = usersFlow.value

    override suspend fun getUser(id: String): UserEntity? =
        usersFlow.value.find { it.id == id }

    override suspend fun upsertUsers(users: List<UserEntity>) {
        val incomingIds = users.map { it.id }.toSet()
        usersFlow.update { current ->
            current.filterNot { it.id in incomingIds } + users
        }
    }

    override suspend fun clear() {
        usersFlow.value = emptyList()
    }
}
