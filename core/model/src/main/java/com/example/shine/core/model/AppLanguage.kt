package com.example.shine.core.model

/**
 * Supported application display languages.
 *
 * [SYSTEM] follows the device/OS locale (`languageTag == null`).
 */
enum class AppLanguage(val languageTag: String?) {
    SYSTEM(null),
    ENGLISH("en"),
    VIETNAMESE("vi"),
    ;

    companion object {
        fun fromLanguageTag(tag: String?): AppLanguage {
            if (tag.isNullOrBlank()) return SYSTEM
            val normalized = tag.trim()
            return entries.firstOrNull { language ->
                language.languageTag != null && normalized.startsWith(language.languageTag, ignoreCase = true)
            } ?: SYSTEM
        }
    }
}
