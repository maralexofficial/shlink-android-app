package xyz.maralex.linkpilot.core.data.shorturl

import okhttp3.ResponseBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.shorturl.NonOrphanVisit
import xyz.maralex.linkpilot.domain.shorturl.ShlinkDomain
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlDraft
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlPage
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlPagination
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlQuery
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlRepository
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlUpdate
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlVisit
import xyz.maralex.linkpilot.domain.shorturl.VISIT_HISTORY_DAYS
import xyz.maralex.linkpilot.domain.shorturl.WeeklyTopLinksResult
import xyz.maralex.linkpilot.domain.shorturl.parseShlinkInstant
import xyz.maralex.linkpilot.domain.shorturl.rankWeeklyTopLinks

private const val TAGS_PAGE_SIZE = 100
private const val MAX_TAG_PAGES = 10_000
private const val VISITS_PAGE_SIZE = 100
private const val MAX_VISIT_PAGES = 10_000
/** Bounds the per-link history fetch: a very busy link never costs more than this many pages. */
private const val MAX_RECENT_VISIT_PAGES = 5
/** Bounds the weekly ranking fetch: 10 pages of 100 visits cover 1.000 visits per week. */
private const val MAX_WEEKLY_VISIT_PAGES = 10
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

class RetrofitShortUrlRepository(
    private val profiles: ConnectionProfileRepository,
) : ShortUrlRepository {
    private val apiFactory = ProfileScopedShlinkApiFactory(profiles)

    fun invalidateProfile(profileId: String) = apiFactory.invalidateProfile(profileId)

    override suspend fun list(profileId: String, query: ShortUrlQuery): ShortUrlPage {
        require(query.page >= 1) { "Page must be greater than zero." }
        require(query.itemsPerPage in 1..100) { "Items per page must be between 1 and 100." }
        val response = apiFactory.apiFor(profileId).list(
            page = query.page,
            itemsPerPage = query.itemsPerPage,
            searchTerm = query.searchTerm?.takeIf(String::isNotBlank),
            tags = query.tags.takeIf { it.isNotEmpty() },
            tagsMode = if (query.tags.isEmpty()) null else query.tagsMode.name.lowercase(),
            domain = query.domain,
            orderBy = query.orderBy,
        )
        val root = response.requireJson(profileId, profiles).getJSONObject("shortUrls")
        val pagination = root.getJSONObject("pagination")
        return ShortUrlPage(
            items = root.getJSONArray("data").toShortUrls(),
            pagination = ShortUrlPagination(
                currentPage = pagination.requireInt("currentPage"),
                pagesCount = pagination.requireInt("pagesCount"),
                itemsPerPage = pagination.requireInt("itemsPerPage"),
                itemsInCurrentPage = pagination.requireInt("itemsInCurrentPage"),
                totalItems = pagination.requireInt("totalItems"),
            ),
        )
    }

    override suspend fun get(profileId: String, shortCode: String, domain: String?): ShortUrl =
        apiFactory.apiFor(profileId).get(shortCode, domain).requireJson(profileId, profiles).toShortUrl()

    override suspend fun create(profileId: String, draft: ShortUrlDraft): ShortUrl {
        val body = JSONObject()
            .put("longUrl", draft.longUrl.trim())
            .apply {
                draft.customSlug?.takeIf(String::isNotBlank)?.let { put("customSlug", it.trim()) }
                draft.domain?.takeIf(String::isNotBlank)?.let { put("domain", it) }
                draft.title?.takeIf(String::isNotBlank)?.let { put("title", it.trim()) }
                if (draft.tags.isNotEmpty()) put("tags", JSONArray(draft.tags.distinct()))
            }
        return apiFactory.apiFor(profileId).create(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .requireJson(profileId, profiles).toShortUrl()
    }

    override suspend fun update(
        profileId: String,
        shortCode: String,
        update: ShortUrlUpdate,
        domain: String?,
    ): ShortUrl {
        val body = JSONObject().apply {
            update.longUrl?.let { put("longUrl", it) }
            update.title?.let { put("title", it) }
            update.tags?.let { put("tags", JSONArray(it.distinct())) }
            update.validSince?.let { put("validSince", it) }
            update.validUntil?.let { put("validUntil", it) }
            update.maxVisits?.let { put("maxVisits", it) }
            update.crawlable?.let { put("crawlable", it) }
            update.forwardQuery?.let { put("forwardQuery", it) }
        }
        require(body.length() > 0) { "At least one editable field is required." }
        return apiFactory.apiFor(profileId).update(
            shortCode, domain, body.toString().toRequestBody(JSON_MEDIA_TYPE),
        ).requireJson(profileId, profiles).toShortUrl()
    }

    override suspend fun delete(profileId: String, shortCode: String, domain: String?) {
        apiFactory.apiFor(profileId).delete(shortCode, domain).requireSuccess(profileId, profiles)
    }

    override suspend fun getDomains(profileId: String): List<ShlinkDomain> {
        val data = apiFactory.apiFor(profileId).domains().requireJson(profileId, profiles)
            .getJSONObject("domains").getJSONArray("data")
        return List(data.length()) { index ->
            data.getJSONObject(index).let {
                ShlinkDomain(domain = it.getString("domain"), isDefault = it.optBoolean("isDefault"))
            }
        }
    }

    override suspend fun getTags(profileId: String): List<String> {
        val api = apiFactory.apiFor(profileId)
        val tags = linkedSetOf<String>()
        var page = 1
        var pagesCount = 1
        do {
            val root = api.tags(page = page, itemsPerPage = TAGS_PAGE_SIZE)
                .requireJson(profileId, profiles).getJSONObject("tags")
            val data = root.getJSONArray("data")
            repeat(data.length()) { index -> tags += data.getString(index) }
            pagesCount = root.getJSONObject("pagination").requireInt("pagesCount")
            if (pagesCount < 0 || pagesCount > MAX_TAG_PAGES) {
                throw IllegalStateException("Shlink returned an invalid tag pagination range.")
            }
            page++
        } while (page <= pagesCount)
        return tags.toList()
    }

    /**
     * Reads the newest non-bot visits of one short URL, newest first.
     * Stops early once a visit falls outside the [VISIT_HISTORY_DAYS]
     * window (older pages can only be older), and never reads more than
     * [MAX_RECENT_VISIT_PAGES] pages.
     */
    override suspend fun getRecentVisits(profileId: String, shortCode: String, domain: String?): List<ShortUrlVisit> {
        val api = apiFactory.apiFor(profileId)
        val windowStart = Instant.now().minus(VISIT_HISTORY_DAYS.toLong(), ChronoUnit.DAYS)
        val visits = mutableListOf<ShortUrlVisit>()
        var page = 1
        var pagesCount = 1
        // The newest visit overall is always kept, so the last-visit date
        // stays exact even when it is older than the window.
        var firstVisit = true
        do {
            val root = api.shortUrlVisits(shortCode, domain, page, VISITS_PAGE_SIZE, excludeBots = true)
                .requireJson(profileId, profiles).getJSONObject("visits")
            val data = root.getJSONArray("data")
            var pastWindow = false
            repeat(data.length()) { index ->
                val visit = data.getJSONObject(index).toShortUrlVisit() ?: return@repeat
                val instant = parseShlinkInstant(visit.date)
                if (instant != null && instant.isBefore(windowStart) && !firstVisit) {
                    pastWindow = true
                } else {
                    visits += visit
                }
                firstVisit = false
            }
            pagesCount = root.getJSONObject("pagination").requireInt("pagesCount")
            if (pagesCount < 0 || pagesCount > MAX_VISIT_PAGES) {
                throw IllegalStateException("Shlink returned an invalid visits pagination range.")
            }
            page++
            if (pastWindow) break
        } while (page <= pagesCount && page <= MAX_RECENT_VISIT_PAGES)
        return visits
    }

    /**
     * Ranks the most-visited short links of the last [VISIT_HISTORY_DAYS]
     * days by reading the server's global non-orphan visits in that
     * window (newest first) and counting per short code on the client.
     * The fetch is bounded to [MAX_WEEKLY_VISIT_PAGES] pages; when the
     * server had more visits than that, the result is marked [capped]
     * so the UI can say the ranking is based on the most recent visits.
     */
    override suspend fun getWeeklyTopLinks(profileId: String): WeeklyTopLinksResult {
        val api = apiFactory.apiFor(profileId)
        val end = Instant.now()
        val start = end.minus(VISIT_HISTORY_DAYS.toLong(), ChronoUnit.DAYS)
        val visits = mutableListOf<NonOrphanVisit>()
        var page = 1
        var pagesCount = 1
        do {
            val root = api.nonOrphanVisits(
                page = page,
                itemsPerPage = VISITS_PAGE_SIZE,
                startDate = formatVisitWindow(start),
                endDate = formatVisitWindow(end),
                excludeBots = true,
            ).requireJson(profileId, profiles).getJSONObject("visits")
            visits += root.getJSONArray("data").toNonOrphanVisits()
            pagesCount = root.getJSONObject("pagination").requireInt("pagesCount")
            if (pagesCount < 0 || pagesCount > MAX_VISIT_PAGES) {
                throw IllegalStateException("Shlink returned an invalid visits pagination range.")
            }
            page++
        } while (page <= pagesCount && page <= MAX_WEEKLY_VISIT_PAGES)
        return WeeklyTopLinksResult(
            links = rankWeeklyTopLinks(visits),
            visitsExamined = visits.size,
            capped = page <= pagesCount,
        )
    }

    /** Formats an instant as the ISO-8601 date Shlink expects for date filters. */
    private fun formatVisitWindow(instant: Instant): String =
        DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(instant.atOffset(ZoneOffset.UTC))
}
