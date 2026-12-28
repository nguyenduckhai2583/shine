package com.example.shine.core.data.repository

import com.example.shine.core.common.di.IoDispatcher
import com.example.shine.core.data.security.BiometricAvailabilityChecker
import com.example.shine.core.datastore.UserPreferencesDataSource
import com.example.shine.core.model.BiometricAvailability
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DmLockRepositoryImpl @Inject constructor(
    private val userPreferences: UserPreferencesDataSource,
    private val availabilityChecker: BiometricAvailabilityChecker,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DmLockRepository {

    override val isDmLockEnabled: Flow<Boolean> = userPreferences.isDmLockEnabled

    override suspend fun checkAvailability(): BiometricAvailability = withContext(ioDispatcher) {
        availabilityChecker.checkAvailability()
    }

    override suspend fun setDmLockEnabled(enabled: Boolean) {
        userPreferences.setDmLockEnabled(enabled)
    }
}
