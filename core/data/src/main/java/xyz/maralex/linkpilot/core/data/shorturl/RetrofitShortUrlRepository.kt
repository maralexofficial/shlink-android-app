package xyz.maralex.linkpilot.core.data.shorturl

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.shorturl.ShlinkDomain
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlDraft
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlException
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlPage
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlPagination
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlQuery
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlRepository
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlUpdate
import java.util.concurrent.TimeUnit
import java.security.MessageDigest

private const val API_VERSION = "v3"
private const val TAGS_PAGE_SIZE = 100
private const val MAX_TAG_PAGES = 10_000
private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

private interface ShlinkShortUrlApi {
    @GET("rest/$API_VERSION/short-urls")
    suspend fun list(
        @Query("page") page: Int,
        @Query("itemsPerPage") itemsPerPage: Int,
        @Query("searchTerm") searchTerm: String?,
        @Query("tags[]") tags: List<String>?,
        @Query("tagsMode") tagsMode: String?,
        @Query("domain") domain: String?,
        @Query("orderBy") orderBy: String,
    ): Response<ResponseBody>

    @GET("rest/$API_VERSION/short-urls/{shortCode}")
    suspend fun get(
        @Path("shortCode") shortCode: String,
        @Query("domain") domain: String?,
    ): Response<ResponseBody>

    @POST("rest/$API_VERSION/short-urls")
    suspend fun create(@Body body: okhttp3.RequestBody): Response<ResponseBody>

    @PATCH("rest/$API_VERSION/short-urls/{shortCode}")
    suspend fun update(
        @Path("shortCode") shortCode: String,
        @Query("domain") domain: String?,
        @Body body: okhttp3.RequestBody,
    ): Response<ResponseBody>

    @DELETE("rest/$API_VERSION/short-urls/{shortCode}")
    suspend fun delete(
        @Path("shortCode") shortCode: String,
        @Query("domain") domain: String?,
    ): Response<ResponseBody>

    @GET("rest/$API_VERSION/domains")
    suspend fun domains(): Response<ResponseBody>

    @GET("rest/$API_VERSION/tags")
    suspend fun tags(
        @Query("page") page: Int,
        @Query("itemsPerPage") itemsPerPage: Int,
    ): Response<ResponseBody>
}

class ShlinkApiException(
    val status: Int,
    val problemType: String?,
    val title: String?,
    val detail: String?,
    val invalidElements: List<String>,
    val problemStatus: Int?,
) : ShortUrlException(status.toFailureReason(), title ?: "Shlink request failed.")

class RetrofitShortUrlRepository(
    private val profiles: ConnectionProfileRepository,
) : ShortUrlRepository {
    private data class CachedApi(
        val baseUrl: String,
        val credentialFingerprint: String,
        val client: OkHttpClient,
        val service: ShlinkShortUrlApi,
    )

    /*
     * One Retrofit/OkHttp stack per profile configuration. The API key itself is
     * captured only by the request interceptor; the cache retains only its digest.
     */
    private val apiCache = mutableMapOf<String, CachedApi>()
    private val profileGenerations = mutableMapOf<String, Long>()

    /**
     * Drops the profile-scoped service and cancels calls that still hold its
     * credential interceptor. A generation guard prevents an apiFor() call
     * that started before the invalidation from repopulating the cache.
     */
    fun invalidateProfile(profileId: String) {
        val cached = synchronized(apiCache) {
            profileGenerations[profileId] = (profileGenerations[profileId] ?: 0L) + 1L
            apiCache.remove(profileId)
        }
        cached?.client?.let { client ->
            client.dispatcher.cancelAll()
            client.connectionPool.evictAll()
        }
    }

    override suspend fun list(profileId: String, query: ShortUrlQuery): ShortUrlPage {
        require(query.page >= 1) { "Page must be greater than zero." }
        require(query.itemsPerPage in 1..100) { "Items per page must be between 1 and 100." }
        val api = apiFor(profileId)
        val response = api.list(
            page = query.page,
            itemsPerPage = query.itemsPerPage,
            searchTerm = query.searchTerm?.takeIf(String::isNotBlank),
            tags = query.tags.takeIf { it.isNotEmpty() },
            tagsMode = if (query.tags.isEmpty()) null else query.tagsMode.name.lowercase(),
            domain = query.domain,
            orderBy = query.orderBy,
        )
        val json = response.requireJson(profileId)
        val root = json.getJSONObject("shortUrls")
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

    override suspend fun get(profileId: String, shortCode: String, domain: String?): ShortUrl {
        val response = apiFor(profileId).get(shortCode, domain)
        return response.requireJson(profileId).toShortUrl()
    }

    override suspend fun create(profileId: String, draft: ShortUrlDraft): ShortUrl {
        val body = JSONObject()
            .put("longUrl", draft.longUrl.trim())
            .apply {
                draft.customSlug?.takeIf(String::isNotBlank)?.let { put("customSlug", it.trim()) }
                draft.domain?.takeIf(String::isNotBlank)?.let { put("domain", it) }
                draft.title?.takeIf(String::isNotBlank)?.let { put("title", it.trim()) }
                if (draft.tags.isNotEmpty()) put("tags", JSONArray(draft.tags.distinct()))
            }
        return apiFor(profileId).create(body.toString().toRequestBody(JSON_MEDIA_TYPE))
            .requireJson(profileId).toShortUrl()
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
        return apiFor(profileId).update(
            shortCode,
            domain,
            body.toString().toRequestBody(JSON_MEDIA_TYPE),
        ).requireJson(profileId).toShortUrl()
    }

    override suspend fun delete(profileId: String, shortCode: String, domain: String?) {
        apiFor(profileId).delete(shortCode, domain).requireSuccess(profileId)
    }

    override suspend fun getDomains(profileId: String): List<ShlinkDomain> {
        val data = apiFor(profileId).domains().requireJson(profileId)
            .getJSONObject("domains").getJSONArray("data")
        return List(data.length()) { index ->
            data.getJSONObject(index).let {
                ShlinkDomain(
                    domain = it.getString("domain"),
                    isDefault = it.optBoolean("isDefault"),
                )
            }
        }
    }

    override suspend fun getTags(profileId: String): List<String> {
        val api = apiFor(profileId)
        val tags = linkedSetOf<String>()
        var page = 1
        var pagesCount = 1

        do {
            val root = api.tags(page = page, itemsPerPage = TAGS_PAGE_SIZE)
                .requireJson(profileId).getJSONObject("tags")
            val data = root.getJSONArray("data")
            repeat(data.length()) { index ->
                tags += data.getString(index)
            }

            val pagination = root.getJSONObject("pagination")
            pagesCount = pagination.requireInt("pagesCount")
            if (pagesCount < 0 || pagesCount > MAX_TAG_PAGES) {
                throw IllegalStateException("Shlink returned an invalid tag pagination range.")
            }
            page++
        } while (page <= pagesCount)

        return tags.toList()
    }

    private suspend fun apiFor(profileId: String): ShlinkShortUrlApi {
        val generation = synchronized(apiCache) { profileGenerations[profileId] ?: 0L }
        val profile = profiles.getProfile(profileId)
        if (profile == null) {
            invalidateProfile(profileId)
            throw IllegalArgumentException("Connection profile does not exist.")
        }
        val apiKey = profiles.getApiKey(profileId)?.takeIf(String::isNotBlank)
        if (apiKey == null) {
            invalidateProfile(profileId)
            throw IllegalStateException("Connection credentials are unavailable.")
        }

        val baseUrl = profile.serverUrl.trimEnd('/') + "/"
        val credentialFingerprint = MessageDigest.getInstance("SHA-256")
            .digest(apiKey.toByteArray(Charsets.UTF_8))
            .joinToString("") { byte -> "%02x".format(byte) }

        return synchronized(apiCache) {
            if ((profileGenerations[profileId] ?: 0L) != generation) {
                throw IllegalStateException("Connection profile changed during request setup.")
            }
            val cached = apiCache[profileId]
            if (cached != null &&
                cached.baseUrl == baseUrl &&
                cached.credentialFingerprint == credentialFingerprint
            ) {
                cached.service
            } else {
                cached?.client?.let { oldClient ->
                    oldClient.dispatcher.cancelAll()
                    oldClient.connectionPool.evictAll()
                }
                val auth = Interceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("X-Api-Key", apiKey)
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                val client = OkHttpClient.Builder()
                    .addInterceptor(auth)
                    .followRedirects(false)
                    .followSslRedirects(false)
                    .connectTimeout(15, TimeUnit.SECONDS)
                    .readTimeout(20, TimeUnit.SECONDS)
                    .callTimeout(30, TimeUnit.SECONDS)
                    .build()
                val service = Retrofit.Builder()
                    .baseUrl(baseUrl)
                    .client(client)
                    .build()
                    .create(ShlinkShortUrlApi::class.java)
                apiCache[profileId] = CachedApi(baseUrl, credentialFingerprint, client, service)
                service
            }
        }
    }

    private suspend fun Response<ResponseBody>.requireJson(profileId: String): JSONObject {
        val payload = if (isSuccessful) {
            body()?.use { it.string() }.orEmpty()
        } else {
            errorBody()?.use { it.string() }.orEmpty()
        }
        if (!isSuccessful) throw toShlinkException(payload, profiles.getApiKey(profileId).orEmpty())
        return try {
            JSONObject(payload)
        } catch (_: Exception) {
            throw IllegalStateException("Shlink returned an invalid JSON response.")
        }
    }

    private suspend fun Response<ResponseBody>.requireSuccess(profileId: String) {
        if (isSuccessful) {
            body()?.close()
            return
        }
        val payload = errorBody()?.use { it.string() }.orEmpty()
        throw toShlinkException(payload, profiles.getApiKey(profileId).orEmpty())
    }

    private fun Response<ResponseBody>.toShlinkException(payload: String, apiKey: String): ShlinkApiException {
        val problem = try { JSONObject(payload) } catch (_: Exception) { JSONObject() }
        val secret = apiKey.takeIf(String::isNotBlank)
        fun redact(value: String?): String? = value?.let { text ->
            secret?.let { text.replace(it, "[redacted]") } ?: text
        }
        val payloadStatus = (problem.opt("status") as? Number)?.toInt()
        return ShlinkApiException(
            status = code(),
            problemType = problem.optString("type").takeIf(String::isNotBlank),
            title = redact(problem.optString("title").takeIf(String::isNotBlank)),
            detail = redact(problem.optString("detail").takeIf(String::isNotBlank)),
            invalidElements = problem.optJSONArray("invalidElements")
                ?.let { elements -> runCatching { elements.toStrictStringList() }.getOrDefault(emptyList()) }
                .orEmpty()
                .mapNotNull { redact(it) },
            // The HTTP response status is authoritative; retain the payload value only
            // for diagnostics when it is present and numeric.
            problemStatus = payloadStatus,
        )
    }
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return toStrictStringList()
}

private fun JSONArray.toStrictStringList(): List<String> = List(length()) { index ->
    get(index) as? String ?: throw IllegalStateException("Shlink returned an invalid string array.")
}

private fun JSONObject.requireString(name: String): String =
    opt(name) as? String ?: throw IllegalStateException("Shlink response is missing a valid '$name' field.")

private fun JSONObject.requireLong(name: String): Long =
    (opt(name) as? Number)?.toLong()
        ?: throw IllegalStateException("Shlink response is missing a valid '$name' field.")

private fun JSONObject.requireInt(name: String): Int {
    val value = opt(name) as? Number
        ?: throw IllegalStateException("Shlink response is missing a valid '$name' field.")
    val longValue = value.toLong()
    if (longValue !in Int.MIN_VALUE..Int.MAX_VALUE || value.toDouble() != longValue.toDouble()) {
        throw IllegalStateException("Shlink response contains an invalid '$name' field.")
    }
    return longValue.toInt()
}

private fun JSONArray.toShortUrls(): List<ShortUrl> =
    List(length()) { index -> getJSONObject(index).toShortUrl() }

private fun JSONObject.toShortUrl(): ShortUrl {
    val visits = getJSONObject("visitsSummary")
    val meta = optJSONObject("meta") ?: JSONObject()
    val tagsArray = getJSONArray("tags")
    return ShortUrl(
        shortCode = requireString("shortCode"),
        shortUrl = requireString("shortUrl"),
        longUrl = requireString("longUrl"),
        dateCreated = requireString("dateCreated"),
        totalVisits = visits.requireLong("total"),
        nonBotVisits = visits.requireLong("nonBots"),
        botVisits = visits.requireLong("bots"),
        tags = tagsArray.toStrictStringList(),
        validSince = meta.optNullableString("validSince"),
        validUntil = meta.optNullableString("validUntil"),
        maxVisits = meta.optNullableLong("maxVisits"),
        domain = optNullableString("domain"),
        title = optNullableString("title"),
        crawlable = optBoolean("crawlable"),
        forwardQuery = optBoolean("forwardQuery"),
        hasRedirectRules = optBoolean("hasRedirectRules"),
    )
}

private fun JSONObject.optNullableString(name: String): String? =
    if (!has(name) || isNull(name)) null else optString(name)

private fun JSONObject.optNullableLong(name: String): Long? =
    if (!has(name) || isNull(name)) null else optLong(name)


private fun Int.toFailureReason(): ShortUrlFailureReason = when (this) {
    401 -> ShortUrlFailureReason.AUTHENTICATION
    403 -> ShortUrlFailureReason.PERMISSION_DENIED
    404 -> ShortUrlFailureReason.NOT_FOUND
    409 -> ShortUrlFailureReason.CONFLICT
    422 -> ShortUrlFailureReason.REJECTED
    429 -> ShortUrlFailureReason.RATE_LIMITED
    in 500..599 -> ShortUrlFailureReason.SERVER
    in 400..499 -> ShortUrlFailureReason.VALIDATION
    else -> ShortUrlFailureReason.UNKNOWN
}
