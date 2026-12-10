package xyz.maralex.linkpilot.domain.shorturl

interface ShortUrlRepository {
    suspend fun list(profileId: String, query: ShortUrlQuery): ShortUrlPage
    suspend fun get(profileId: String, shortCode: String, domain: String? = null): ShortUrl
    suspend fun create(profileId: String, draft: ShortUrlDraft): ShortUrl
    suspend fun update(profileId: String, shortCode: String, update: ShortUrlUpdate, domain: String? = null): ShortUrl
    suspend fun delete(profileId: String, shortCode: String, domain: String? = null)
    suspend fun getDomains(profileId: String): List<ShlinkDomain>
    suspend fun getTags(profileId: String): List<String>

    /**
     * Newest non-bot visits of one short URL, newest first. The fetch is
     * bounded (see the data layer): it stops once it has read past the
     * visit-history window or a page cap, so a very busy link does not
     * cost an unbounded number of requests. The newest visit is always
     * kept, so the last-visit date stays exact even when it is older
     * than the window.
     */
    suspend fun getRecentVisits(profileId: String, shortCode: String, domain: String? = null): List<ShortUrlVisit>

    /**
     * Most-visited short links of the last [VISIT_HISTORY_DAYS] days,
     * ranked by non-bot visits in that window. The ranking is computed
     * from the server's global non-orphan visits list, so it counts real
     * weekly visits rather than all-time totals.
     */
    suspend fun getWeeklyTopLinks(profileId: String): WeeklyTopLinksResult
}
