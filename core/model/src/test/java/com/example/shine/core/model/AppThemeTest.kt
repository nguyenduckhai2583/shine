package com.example.shine.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AppThemeTest {

    @Test
    fun fromStorageKey_whenNullOrBlank_returnsSystem() {
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorageKey(null))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorageKey(""))
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorageKey("   "))
    }

    @Test
    fun fromStorageKey_whenValid_returnsMatchingTheme() {
        assertEquals(AppTheme.LIGHT, AppTheme.fromStorageKey("light"))
        assertEquals(AppTheme.DARK, AppTheme.fromStorageKey("DARK"))
        assertEquals(AppTheme.OCEAN, AppTheme.fromStorageKey(" ocean "))
    }

    @Test
    fun fromStorageKey_whenUnknown_returnsSystem() {
        assertEquals(AppTheme.SYSTEM, AppTheme.fromStorageKey("unknown"))
    }
}

