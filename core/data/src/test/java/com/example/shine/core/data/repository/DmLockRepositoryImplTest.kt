package com.example.shine.core.data.repository

import androidx.datastore.preferences.core.emptyPreferences
import com.example.shine.core.datastore.InMemoryDataStore
import com.example.shine.core.datastore.UserPreferencesDataSource
import com.example.shine.core.model.BiometricAvailability
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DmLockRepositoryImplTest {

    private lateinit var userPreferences: UserPreferencesDataSource
    private var availability: BiometricAvailability = BiometricAvailability.AVAILABLE
    private lateinit var repository: DmLockRepositoryImpl

    @Before
    fun setUp() {
        userPreferences = UserPreferencesDataSource(InMemoryDataStore(emptyPreferences()))
        repository = DmLockRepositoryImpl(
            userPreferences = userPreferences,
            availabilityChecker = { availability },
            ioDispatcher = UnconfinedTestDispatcher(),
        )
    }

    @Test
    fun setDmLockEnabled_whenUpdated_persistsAndEmitsFlow() = runTest {
        assertFalse(repository.isDmLockEnabled.first())

        repository.setDmLockEnabled(enabled = true)
        assertTrue(repository.isDmLockEnabled.first())

        repository.setDmLockEnabled(enabled = false)
        assertFalse(repository.isDmLockEnabled.first())
    }

    @Test
    fun checkAvailability_delegatesToAvailabilityChecker() = runTest {
        assertEquals(BiometricAvailability.AVAILABLE, repository.checkAvailability())

        availability = BiometricAvailability.NOT_ENROLLED
        assertEquals(BiometricAvailability.NOT_ENROLLED, repository.checkAvailability())
    }
}
