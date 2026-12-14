package com.example.shine.core.data.locale

import com.example.shine.core.model.AppLanguage
import kotlinx.coroutines.flow.StateFlow

/**
 * Manages the per-app display language using AndroidX AppCompatDelegate.
 */
interface AppLocaleManager {
    val currentLanguage: StateFlow<AppLanguage>

    fun setLanguage(language: AppLanguage)

    fun refresh()
}
