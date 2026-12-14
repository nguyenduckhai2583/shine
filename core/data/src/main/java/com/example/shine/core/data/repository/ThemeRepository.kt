package com.example.shine.core.data.repository

import com.example.shine.core.model.AppTheme
import kotlinx.coroutines.flow.Flow

interface ThemeRepository {
    val appTheme: Flow<AppTheme>
    suspend fun setAppTheme(theme: AppTheme)
}
