package com.example.shine.core.model

/**
 * Supported application visual themes.
 *
 * [SYSTEM] follows the device dark/light setting.
 * [OCEAN] is a custom teal/ocean-blue theme.
 */
enum class AppTheme(val storageKey: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark"),
    OCEAN("ocean"),
    ;

    companion object {
        fun fromStorageKey(key: String?): AppTheme {
            if (key.isNullOrBlank()) return SYSTEM
            return entries.firstOrNull { it.storageKey.equals(key.trim(), ignoreCase = true) }
                ?: SYSTEM
        }
    }
}
