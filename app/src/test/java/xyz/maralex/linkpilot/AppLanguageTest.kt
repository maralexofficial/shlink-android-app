package xyz.maralex.linkpilot

import org.junit.Assert.assertEquals
import org.junit.Test

class AppLanguageTest {
    @Test
    fun explicitLanguageOverridesSystemLanguage() {
        assertEquals("de", AppLanguage.GERMAN.resolve("en"))
        assertEquals("en", AppLanguage.ENGLISH.resolve("de"))
    }

    @Test
    fun systemLanguageUsesEnglishOrGermanFallback() {
        assertEquals("en", AppLanguage.SYSTEM.resolve("en-US"))
        assertEquals("de", AppLanguage.SYSTEM.resolve("de-DE"))
        assertEquals("de", AppLanguage.SYSTEM.resolve("fr-FR"))
    }

    @Test
    fun shortUrlPageSizeIsRestrictedToSupportedValues() {
        assertEquals(10, ShortUrlDisplaySettings.normalizePageSize(10))
        assertEquals(20, ShortUrlDisplaySettings.normalizePageSize(20))
        assertEquals(50, ShortUrlDisplaySettings.normalizePageSize(50))
        assertEquals(100, ShortUrlDisplaySettings.normalizePageSize(100))
        assertEquals(20, ShortUrlDisplaySettings.normalizePageSize(25))
        assertEquals(20, ShortUrlDisplaySettings.normalizePageSize(null))
    }

    @Test
    fun unknownShortUrlLayoutFallsBackToCards() {
        assertEquals(ShortUrlLayout.CARDS, ShortUrlLayout.fromStorage("unknown"))
        assertEquals(ShortUrlLayout.CARDS, ShortUrlLayout.fromStorage(null))
        assertEquals(ShortUrlLayout.LIST, ShortUrlLayout.fromStorage("list"))
    }

    @Test
    fun unknownStoredValueFallsBackToSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorage(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorage("invalid"))
    }
}
