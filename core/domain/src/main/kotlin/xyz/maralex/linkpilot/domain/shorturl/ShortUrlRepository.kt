package xyz.maralex.linkpilot.domain.shorturl

interface ShortUrlRepository {
    suspend fun list(profileId: String, query: ShortUrlQuery): ShortUrlPage
    suspend fun get(profileId: String, shortCode: String, domain: String? = null): ShortUrl
    suspend fun create(profileId: String, draft: ShortUrlDraft): ShortUrl
    suspend fun update(profileId: String, shortCode: String, update: ShortUrlUpdate, domain: String? = null): ShortUrl
    suspend fun delete(profileId: String, shortCode: String, domain: String? = null)
    suspend fun getDomains(profileId: String): List<ShlinkDomain>
    suspend fun getTags(profileId: String): List<String>
}
