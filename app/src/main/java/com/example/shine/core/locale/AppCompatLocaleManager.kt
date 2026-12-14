package com.example.shine.core.locale

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.shine.core.data.locale.AppLocaleManager
import com.example.shine.core.model.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AppCompatLocaleManager @Inject constructor() : AppLocaleManager {

    private val _currentLanguage = MutableStateFlow(readCurrentLanguage())
    override val currentLanguage: StateFlow<AppLanguage> = _currentLanguage.asStateFlow()

    override fun setLanguage(language: AppLanguage) {
        val locales = when (val tag = language.languageTag) {
            null -> LocaleListCompat.getEmptyLocaleList()
            else -> LocaleListCompat.forLanguageTags(tag)
        }
        AppCompatDelegate.setApplicationLocales(locales)
        _currentLanguage.value = language
    }

    override fun refresh() {
        _currentLanguage.value = readCurrentLanguage()
    }

    private fun readCurrentLanguage(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        return if (locales.isEmpty) {
            AppLanguage.SYSTEM
        } else {
            AppLanguage.fromLanguageTag(locales[0]?.toLanguageTag())
        }
    }
}
