package xyz.maralex.linkpilot.ui

import java.util.Locale
import java.util.TimeZone
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

/**
 * Pure JVM tests for ShortUrlDateFormatter. The default time zone is pinned
 * to Europe/Berlin so the expected local times are deterministic regardless
 * of the machine the suite runs on.
 */
class ShortUrlDateFormatterTest {
    private lateinit var previousTimeZone: TimeZone

    @Before
    fun pinTimeZoneToBerlin() {
        previousTimeZone = TimeZone.getDefault()
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Berlin"))
    }

    @After
    fun restoreTimeZone() {
        TimeZone.setDefault(previousTimeZone)
    }

    @Test
    fun formatsUtcTimestampAsLocalBerlinTime() {
        // December is CET (UTC+1).
        assertEquals("09.12.2026 11:30", ShortUrlDateFormatter.format("2026-12-09T10:30:00Z"))
    }

    @Test
    fun formatsOffsetTimestampConvertedToLocalTime() {
        assertEquals("09.12.2026 06:30", ShortUrlDateFormatter.format("2026-12-09T10:30:00+05:00"))
    }

    @Test
    fun formatsOffsetTimestampWithoutConversionWhenAlreadyLocal() {
        // July is CEST (UTC+2), so +02:00 is already local time.
        assertEquals("09.07.2026 10:30", ShortUrlDateFormatter.format("2026-07-09T10:30:00+02:00"))
    }

    @Test
    fun formatsLocalDateTimeWithoutOffsetAsLocalTime() {
        assertEquals("09.12.2026 10:30", ShortUrlDateFormatter.format("2026-12-09T10:30:00"))
    }

    @Test
    fun formatsPlainDateAsStartOfDay() {
        assertEquals("09.12.2026 00:00", ShortUrlDateFormatter.format("2026-12-09"))
    }

    @Test
    fun invalidInputReturnsRawString() {
        assertEquals("not-a-date", ShortUrlDateFormatter.format("not-a-date"))
    }

    @Test
    fun emptyInputReturnsEmptyString() {
        assertEquals("", ShortUrlDateFormatter.format(""))
    }

    @Test
    fun surroundingWhitespaceIsTolerated() {
        assertEquals("09.12.2026 11:30", ShortUrlDateFormatter.format("  2026-12-09T10:30:00Z  "))
    }

    @Test
    fun localeDoesNotChangeNumericOutput() {
        val value = "2026-12-09T10:30:00Z"
        assertEquals(
            ShortUrlDateFormatter.format(value, Locale.GERMANY),
            ShortUrlDateFormatter.format(value, Locale.US),
        )
    }
}
