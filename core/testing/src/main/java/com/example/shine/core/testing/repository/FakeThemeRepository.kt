package com.example.shine.core.testing.repository

import com.example.shine.core.data.repository.ThemeRepository
import com.example.shine.core.model.AppTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeThemeRepository(
    initialTheme: AppTheme = AppTheme.SYSTEM,
) : ThemeRepository {

    private val _appTheme = MutableStateFlow(initialTheme)
    override val appTheme: Flow<AppTheme> = _appTheme.asStateFlow()

    override suspend fun setAppTheme(theme: AppTheme) {
        _appTheme.value = theme
    }
}
