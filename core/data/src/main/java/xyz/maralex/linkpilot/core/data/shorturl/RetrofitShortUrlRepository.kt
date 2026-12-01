package xyz.maralex.linkpilot.core.data.shorturl

import okhttp3.ResponseBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.MediaType.Companion.toMediaType
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.shorturl.ShlinkDomain
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlDraft
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlPage
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlPagination
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlQuery
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlRepository
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlUpdate

private const val TAGS_PAGE_SIZE = 100
private const val MAX_TAG_PAGES = 10_000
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
}
