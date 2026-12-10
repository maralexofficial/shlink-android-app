package xyz.maralex.linkpilot.domain.shorturl

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VisitStatisticsTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val now = Instant.parse("2026-12-10T12:00:00Z")

    @Test
    fun summarizeGroupsVisitsPerDayAndFindsLastVisit() {
        val visits = listOf(
            ShortUrlVisit("2026-12-10T10:00:00+00:00", null, null),
            ShortUrlVisit("2026-12-10T11:00:00+00:00", null, null),
            ShortUrlVisit("2026-12-09T09:00:00+00:00", null, null),
            ShortUrlVisit("2026-12-01T09:00:00+00:00", null, null),
        )

        val stats = summarizeVisits(visits, now = now, zone = zone)

        assertEquals("2026-12-10T11:00:00+00:00", stats.lastVisitDate)
        assertEquals(3L, stats.visitsInWindow)
        assertEquals(7, stats.visitsPerDay.size)
        assertEquals(LocalDate.of(2026, 12, 4), stats.visitsPerDay.first().date)
        assertEquals(0L, stats.visitsPerDay.first().count)
        assertEquals(1L, stats.visitsPerDay[5].count)
        assertEquals(2L, stats.visitsPerDay.last().count)
        assertEquals(LocalDate.of(2026, 12, 10), stats.visitsPerDay.last().date)
    }

    @Test
    fun summarizeWithNoVisitsReportsEmptyWeek() {
        val stats = summarizeVisits(emptyList(), now = now, zone = zone)

        assertNull(stats.lastVisitDate)
        assertEquals(0L, stats.visitsInWindow)
        assertEquals(7, stats.visitsPerDay.size)
        assertTrue(stats.visitsPerDay.all { it.count == 0L })
    }

    @Test
    fun summarizeIgnoresUnparsableDates() {
        val visits = listOf(
            ShortUrlVisit("not a date", null, null),
            ShortUrlVisit("", null, null),
            ShortUrlVisit("2026-12-10T10:00:00+00:00", null, null),
        )

        val stats = summarizeVisits(visits, now = now, zone = zone)

        assertEquals("2026-12-10T10:00:00+00:00", stats.lastVisitDate)
        assertEquals(1L, stats.visitsInWindow)
    }

    @Test
    fun summarizeKeepsLastVisitOutsideTheWindow() {
        val visits = listOf(ShortUrlVisit("2026-11-20T10:00:00+00:00", null, null))

        val stats = summarizeVisits(visits, now = now, zone = zone)

        assertEquals("2026-11-20T10:00:00+00:00", stats.lastVisitDate)
        assertEquals(0L, stats.visitsInWindow)
        assertTrue(stats.visitsPerDay.all { it.count == 0L })
    }

    @Test(expected = IllegalArgumentException::class)
    fun summarizeRequiresAtLeastOneDay() {
        summarizeVisits(emptyList(), days = 0, now = now, zone = zone)
    }

    @Test
    fun rankOrdersByVisitCountWithStableTieBreak() {
        val visits = listOf(
            nonOrphanVisit("b"),
            nonOrphanVisit("a"),
            nonOrphanVisit("b"),
            nonOrphanVisit("c"),
            nonOrphanVisit("a"),
            nonOrphanVisit("b"),
            nonOrphanVisit("a"),
        )

        val ranked = rankWeeklyTopLinks(visits, limit = 2)

        assertEquals(listOf("a", "b"), ranked.map { it.shortCode })
        assertEquals(listOf(3L, 3L), ranked.map { it.weeklyVisits })
    }

    @Test
    fun rankReturnsEmptyForNoVisitsAndRespectsZeroLimit() {
        assertTrue(rankWeeklyTopLinks(emptyList()).isEmpty())
        assertTrue(rankWeeklyTopLinks(listOf(nonOrphanVisit("a")), limit = 0).isEmpty())
    }

    @Test
    fun parseShlinkInstantParsesKnownShapes() {
        assertEquals(Instant.parse("2026-12-10T10:00:00Z"), parseShlinkInstant("2026-12-10T10:00:00+00:00"))
        assertEquals(Instant.parse("2026-12-10T10:00:00Z"), parseShlinkInstant("2026-12-10T10:00:00Z"))
        assertEquals(LocalDate.of(2026, 12, 10), parseShlinkInstant("2026-12-10")?.atZone(zone)?.toLocalDate())
        assertNull(parseShlinkInstant("not a date"))
        assertNull(parseShlinkInstant("  "))
    }

    private fun nonOrphanVisit(shortCode: String) = NonOrphanVisit(
        shortCode = shortCode,
        shortUrl = "https://s.example/$shortCode",
        title = null,
        domain = null,
        date = "2026-12-10T10:00:00+00:00",
    )
}
