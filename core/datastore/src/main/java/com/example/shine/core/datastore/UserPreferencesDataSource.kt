package com.example.shine.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.shine.core.datastore.di.UserPreferencesDataStore
import com.example.shine.core.model.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferencesDataSource @Inject constructor(
    @UserPreferencesDataStore private val dataStore: DataStore<Preferences>,
) {
    val appTheme: Flow<AppTheme> = dataStore.data.map { prefs ->
        AppTheme.fromStorageKey(prefs[KEY_APP_THEME])
    }

    suspend fun setAppTheme(theme: AppTheme) {
        dataStore.edit { prefs ->
            prefs[KEY_APP_THEME] = theme.storageKey
        }
    }

    private companion object {
        val KEY_APP_THEME = stringPreferencesKey("app_theme")
    }
}
