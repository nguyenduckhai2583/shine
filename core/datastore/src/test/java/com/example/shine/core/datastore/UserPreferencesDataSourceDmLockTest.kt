package com.example.shine.core.datastore

import androidx.datastore.preferences.core.emptyPreferences
import com.example.shine.core.model.AppTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class UserPreferencesDataSourceDmLockTest {

    private lateinit var dataSource: UserPreferencesDataSource

    @Before
    fun setUp() {
        dataSource = UserPreferencesDataSource(InMemoryDataStore(emptyPreferences()))
    }

    @Test
    fun isDmLockEnabled_whenEmpty_returnsFalse() = runTest {
        assertFalse(dataSource.isDmLockEnabled.first())
    }

    @Test
    fun setDmLockEnabled_whenUpdated_persistsValueAndPreservesAppTheme() = runTest {
        dataSource.setAppTheme(AppTheme.DARK)

        dataSource.setDmLockEnabled(true)

        assertTrue(dataSource.isDmLockEnabled.first())
        assertEquals(AppTheme.DARK, dataSource.appTheme.first())

        dataSource.setDmLockEnabled(false)
        assertFalse(dataSource.isDmLockEnabled.first())
        assertEquals(AppTheme.DARK, dataSource.appTheme.first())
    }
}
