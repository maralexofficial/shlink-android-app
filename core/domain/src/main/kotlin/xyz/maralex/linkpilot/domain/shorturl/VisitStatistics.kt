package xyz.maralex.linkpilot.domain.shorturl

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Number of days the visit history covers, including today. */
const val VISIT_HISTORY_DAYS = 7

/** Maximum number of short links shown in the weekly top-links section. */
const val WEEKLY_TOP_LINKS_LIMIT = 5

/** One recorded visit to a short URL, as returned by Shlink. */
data class ShortUrlVisit(
    val date: String,
    val referer: String?,
    val userAgent: String?,
)

/**
 * One non-orphan visit across all short URLs, as returned by Shlink's
 * global visits list. The embedded short URL identifies the link the
 * visit belongs to.
 */
data class NonOrphanVisit(
    val shortCode: String,
    val shortUrl: String,
    val title: String?,
    val domain: String?,
    val date: String,
)

/** One short link ranked by its visits in the weekly window. */
data class WeeklyTopLink(
    val shortCode: String,
    val shortUrl: String,
    val title: String?,
    val domain: String?,
    val weeklyVisits: Long,
)

/**
 * Result of the weekly top-links query: the ranking plus how much raw
 * data it is based on. [capped] is true when the server had more visits
 * in the window than the bounded fetch read, so the ranking is computed
 * from the most recent [visitsExamined] visits only.
 */
data class WeeklyTopLinksResult(
    val links: List<WeeklyTopLink>,
    val visitsExamined: Int,
    val capped: Boolean,
)

/** Visits on one calendar day. */
data class DailyVisitCount(val date: LocalDate, val count: Long)

/** Per-link visit statistics derived from the raw visit list. */
data class ShortUrlVisitStats(
    /** ISO-8601 date of the newest non-bot visit, or null when there is none. */
    val lastVisitDate: String?,
    /** One entry per day of the window (including days with zero visits), oldest first. */
    val visitsPerDay: List<DailyVisitCount>,
    /** Non-bot visits inside the window. */
    val visitsInWindow: Long,
)

/**
 * Parses the ISO-8601 date strings Shlink returns (for example
 * `2026-12-09T10:30:00+00:00`), lenient about the exact shape.
 * Values that cannot be parsed return null instead of throwing.
 */
fun parseShlinkInstant(value: String): Instant? {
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

/**
 * Summarizes the raw (newest-first) visit list of one short URL: the
 * newest non-bot visit overall, plus visits per day for the last [days]
 * days. Visits with unparsable dates are ignored; days without visits
 * are reported with a count of zero so the history never hides a gap.
 */
fun summarizeVisits(
    visits: List<ShortUrlVisit>,
    days: Int = VISIT_HISTORY_DAYS,
    now: Instant = Instant.now(),
    zone: ZoneId = ZoneId.systemDefault(),
): ShortUrlVisitStats {
    require(days >= 1) { "days must be at least 1." }
    val today = LocalDate.ofInstant(now, zone)
    val windowStart = today.minusDays((days - 1).toLong())
    val parsed = visits.mapNotNull { visit ->
        parseShlinkInstant(visit.date)?.let { instant -> instant to visit }
    }
    val lastVisitDate = parsed.maxByOrNull { it.first }?.second?.date
    val countsByDay = parsed
        .map { it.first.atZone(zone).toLocalDate() }
        .filter { it in windowStart..today }
        .groupingBy { it }.eachCount()
    val visitsPerDay = (0 until days).map { offset ->
        val date = windowStart.plusDays(offset.toLong())
        DailyVisitCount(date, countsByDay[date]?.toLong() ?: 0L)
    }
    return ShortUrlVisitStats(
        lastVisitDate = lastVisitDate,
        visitsPerDay = visitsPerDay,
        visitsInWindow = visitsPerDay.sumOf { it.count },
    )
}

/**
 * Ranks short links by their visits in the weekly window: most visits
 * first, ties broken by short code so the order is stable. Only the
 * first [limit] entries are returned.
 */
fun rankWeeklyTopLinks(
    visits: List<NonOrphanVisit>,
    limit: Int = WEEKLY_TOP_LINKS_LIMIT,
): List<WeeklyTopLink> {
    require(limit >= 0) { "limit must not be negative." }
    return visits
        .groupBy { it.shortCode }
        .map { (shortCode, group) ->
            val first = group.first()
            WeeklyTopLink(shortCode, first.shortUrl, first.title, first.domain, group.size.toLong())
        }
        .sortedWith(compareByDescending<WeeklyTopLink> { it.weeklyVisits }.thenBy { it.shortCode })
        .take(limit)
}
