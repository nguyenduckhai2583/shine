package com.example.shine.core.testing.util

import com.example.shine.core.data.locale.AppLocaleManager
import com.example.shine.core.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeAppLocaleManager(
    initialLanguage: AppLanguage = AppLanguage.SYSTEM,
) : AppLocaleManager {

    private val _currentLanguage = MutableStateFlow(initialLanguage)
    override val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    var refreshCalls: Int = 0
        private set

    override fun setLanguage(language: AppLanguage) {
        _currentLanguage.value = language
    }

    override fun refresh() {
        refreshCalls++
    }
}
