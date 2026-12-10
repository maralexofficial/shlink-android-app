package xyz.maralex.linkpilot.core.data.shorturl

import okhttp3.ResponseBody
import org.json.JSONArray
import org.json.JSONObject
import retrofit2.Response
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.shorturl.NonOrphanVisit
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlVisit

internal suspend fun Response<ResponseBody>.requireJson(
    profileId: String,
    profiles: ConnectionProfileRepository,
): JSONObject {
    val payload = if (isSuccessful) body()?.use { it.string() }.orEmpty()
    else errorBody()?.use { it.string() }.orEmpty()
    if (!isSuccessful) throw toShlinkException(payload, profiles.getApiKey(profileId).orEmpty())
    return try {
        JSONObject(payload)
    } catch (_: Exception) {
        throw IllegalStateException("Shlink returned an invalid JSON response.")
    }
}

internal suspend fun Response<ResponseBody>.requireSuccess(
    profileId: String,
    profiles: ConnectionProfileRepository,
) {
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
        problemStatus = payloadStatus,
    )
}

internal fun JSONArray?.toStringList(): List<String> = if (this == null) emptyList() else toStrictStringList()

private fun JSONArray.toStrictStringList(): List<String> = List(length()) { index ->
    get(index) as? String ?: throw IllegalStateException("Shlink returned an invalid string array.")
}

internal fun JSONObject.requireString(name: String): String =
    opt(name) as? String ?: throw IllegalStateException("Shlink response is missing a valid '$name' field.")

internal fun JSONObject.requireLong(name: String): Long =
    (opt(name) as? Number)?.toLong()
        ?: throw IllegalStateException("Shlink response is missing a valid '$name' field.")

internal fun JSONObject.requireInt(name: String): Int {
    val value = opt(name) as? Number
        ?: throw IllegalStateException("Shlink response is missing a valid '$name' field.")
    val longValue = value.toLong()
    if (longValue !in Int.MIN_VALUE..Int.MAX_VALUE || value.toDouble() != longValue.toDouble()) {
        throw IllegalStateException("Shlink response contains an invalid '$name' field.")
    }
    return longValue.toInt()
}

internal fun JSONArray.toShortUrls() = List(length()) { index -> getJSONObject(index).toShortUrl() }

/**
 * Maps one visit of a short URL. Entries without a usable date are
 * dropped: a single malformed visit must not fail the whole history.
 */
internal fun JSONObject.toShortUrlVisit(): ShortUrlVisit? {
    val date = optString("date").takeIf { it.isNotBlank() } ?: return null
    return ShortUrlVisit(
        date = date,
        referer = optNullableString("referer"),
        userAgent = optNullableString("userAgent"),
    )
}

internal fun JSONArray.toShortUrlVisits(): List<ShortUrlVisit> =
    List(length()) { index -> getJSONObject(index).toShortUrlVisit() }.filterNotNull()

/**
 * Maps one non-orphan visit. The embedded short URL identifies the link
 * the visit belongs to; visits without a usable short URL or date are
 * dropped because they cannot be attributed to a link.
 */
internal fun JSONObject.toNonOrphanVisit(): NonOrphanVisit? {
    val shortUrl = optJSONObject("shortUrl") ?: return null
    val shortCode = shortUrl.optString("shortCode").takeIf { it.isNotBlank() } ?: return null
    val url = shortUrl.optString("shortUrl").takeIf { it.isNotBlank() } ?: return null
    val date = optString("date").takeIf { it.isNotBlank() } ?: return null
    return NonOrphanVisit(
        shortCode = shortCode,
        shortUrl = url,
        title = shortUrl.optNullableString("title"),
        domain = shortUrl.optNullableString("domain"),
        date = date,
    )
}

internal fun JSONArray.toNonOrphanVisits(): List<NonOrphanVisit> =
    List(length()) { index -> getJSONObject(index).toNonOrphanVisit() }.filterNotNull()

internal fun JSONObject.toShortUrl(): xyz.maralex.linkpilot.domain.shorturl.ShortUrl {
    val visits = getJSONObject("visitsSummary")
    val meta = optJSONObject("meta") ?: JSONObject()
    val tagsArray = getJSONArray("tags")
    return xyz.maralex.linkpilot.domain.shorturl.ShortUrl(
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
