package com.example.shine.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLanguageTest {

    @Test
    fun systemLanguage_hasNullLanguageTag() {
        assertNull(AppLanguage.SYSTEM.languageTag)
    }

    @Test
    fun fromLanguageTag_returnsSystem_whenNullOrBlank() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguageTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguageTag(""))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguageTag("   "))
    }

    @Test
    fun fromLanguageTag_returnsVietnamese_whenViOrViVn() {
        assertEquals(AppLanguage.VIETNAMESE, AppLanguage.fromLanguageTag("vi"))
        assertEquals(AppLanguage.VIETNAMESE, AppLanguage.fromLanguageTag("vi-VN"))
        assertEquals(AppLanguage.VIETNAMESE, AppLanguage.fromLanguageTag("VI"))
    }

    @Test
    fun fromLanguageTag_returnsEnglish_whenEnOrEnUs() {
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag("en"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromLanguageTag("en-US"))
    }

    @Test
    fun fromLanguageTag_returnsSystem_whenUnsupported() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromLanguageTag("fr-FR"))
    }
}
