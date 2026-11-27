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
    fun unknownStoredValueFallsBackToSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorage(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromStorage("invalid"))
    }
}
