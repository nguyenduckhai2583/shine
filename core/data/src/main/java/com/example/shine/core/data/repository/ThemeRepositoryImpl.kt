package com.example.shine.core.data.repository

import com.example.shine.core.datastore.UserPreferencesDataSource
import com.example.shine.core.model.AppTheme
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class ThemeRepositoryImpl @Inject constructor(
    private val userPreferencesDataSource: UserPreferencesDataSource,
) : ThemeRepository {

    override val appTheme: Flow<AppTheme> = userPreferencesDataSource.appTheme

    override suspend fun setAppTheme(theme: AppTheme) {
        userPreferencesDataSource.setAppTheme(theme)
    }
}
