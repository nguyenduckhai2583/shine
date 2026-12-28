package com.example.shine.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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

    fun recentChannelIds(workspaceId: String): Flow<List<String>> = dataStore.data.map { prefs ->
        parseRecentChannelIds(prefs[recentChannelIdsKey(workspaceId)])
    }

    suspend fun recordRecentChannel(workspaceId: String, channelId: String) {
        dataStore.edit { prefs ->
            val key = recentChannelIdsKey(workspaceId)
            val updated = (listOf(channelId) + parseRecentChannelIds(prefs[key]))
                .distinct()
                .take(MAX_RECENT_CHANNELS)
            prefs[key] = updated.joinToString(RECENT_CHANNELS_SEPARATOR)
        }
    }

    suspend fun clearRecentChannels() {
        dataStore.edit { prefs ->
            prefs.asMap().keys
                .filter { it.name.startsWith(RECENT_CHANNELS_KEY_PREFIX) }
                .forEach { prefs.remove(it) }
        }
    }

    val isDmLockEnabled: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs[KEY_DM_LOCK_ENABLED] ?: false
    }

    suspend fun setDmLockEnabled(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DM_LOCK_ENABLED] = enabled
        }
    }

    private fun parseRecentChannelIds(raw: String?): List<String> = raw?.split(RECENT_CHANNELS_SEPARATOR)
        ?.filter(String::isNotBlank)
        .orEmpty()

    private fun recentChannelIdsKey(workspaceId: String) = stringPreferencesKey("$RECENT_CHANNELS_KEY_PREFIX$workspaceId")

    private companion object {
        val KEY_APP_THEME = stringPreferencesKey("app_theme")
        val KEY_DM_LOCK_ENABLED = booleanPreferencesKey("dm_lock_enabled")
        const val RECENT_CHANNELS_KEY_PREFIX = "recent_opened_channel_ids_"
        const val RECENT_CHANNELS_SEPARATOR = "\n"
        const val MAX_RECENT_CHANNELS = 5
    }
}
