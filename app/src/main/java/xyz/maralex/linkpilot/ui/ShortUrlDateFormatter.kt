package xyz.maralex.linkpilot.ui

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formats the ISO-8601 date strings Shlink returns (for example
 * `2026-12-09T10:30:00+00:00`) as local `dd.MM.yyyy HH:mm`.
 *
 * Pure Kotlin, no Android context: safe to unit-test on the JVM.
 * Values that cannot be parsed are returned unchanged so the UI never
 * hides a date it does not understand.
 */
object ShortUrlDateFormatter {
    private val outputFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")

    fun format(dateCreated: String, locale: Locale = Locale.getDefault()): String {
        val instant = parse(dateCreated) ?: return dateCreated
        return outputFormatter
            .withLocale(locale)
            .withZone(ZoneId.systemDefault())
            .format(instant)
    }

    private fun parse(value: String): Instant? {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return null
        val zone = ZoneId.systemDefault()
        // Offset date-time, e.g. "2026-12-09T10:30:00+00:00" or "...Z".
        runCatching { java.time.OffsetDateTime.parse(trimmed).toInstant() }.getOrNull()?.let { return it }
        // Instant, e.g. "2026-12-09T10:30:00Z".
        runCatching { Instant.parse(trimmed) }.getOrNull()?.let { return it }
        // Local date-time without offset, e.g. "2026-12-09T10:30:00": read as local time.
        runCatching { LocalDateTime.parse(trimmed).atZone(zone).toInstant() }.getOrNull()?.let { return it }
        // Plain date, e.g. "2026-12-09": start of day, local time.
        runCatching { LocalDate.parse(trimmed).atStartOfDay(zone).toInstant() }.getOrNull()?.let { return it }
        return null
    }
}
