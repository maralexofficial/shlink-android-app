package xyz.maralex.linkpilot.domain.shorturl

import java.net.URI

class ListShortUrlsUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(profileId: String, query: ShortUrlQuery): ShortUrlPage =
        repository.list(profileId, query)
}

class GetShortUrlUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(profileId: String, shortCode: String, domain: String? = null): ShortUrl =
        repository.get(profileId, shortCode, domain)
}

class CreateShortUrlUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(profileId: String, draft: ShortUrlDraft): ShortUrl {
        validateDestinationUrl(draft.longUrl)
        require(draft.customSlug == null || draft.customSlug.isNotBlank()) { "Custom slug cannot be blank." }
        require(draft.tags.all { it.isNotBlank() }) { "Tags must not be blank." }
        return repository.create(profileId, draft.copy(longUrl = draft.longUrl.trim()))
    }
}

class UpdateShortUrlUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(
        profileId: String,
        shortCode: String,
        update: ShortUrlUpdate,
        domain: String? = null,
    ): ShortUrl {
        update.longUrl?.let(::validateDestinationUrl)
        update.tags?.let { tags -> require(tags.all { it.isNotBlank() }) { "Tags must not be blank." } }
        require(listOf(
            update.longUrl, update.title, update.tags, update.validSince,
            update.validUntil, update.maxVisits, update.crawlable, update.forwardQuery,
        ).any { it != null }) { "At least one editable field is required." }
        return repository.update(profileId, shortCode, update.copy(longUrl = update.longUrl?.trim()), domain)
    }
}

private fun validateDestinationUrl(value: String) {
    val candidate = value.trim()
    require(candidate.isNotEmpty()) { "Destination URL is required." }
    val uri = try { URI(candidate) } catch (_: Exception) {
        throw IllegalArgumentException("Destination URL must be a valid absolute HTTP(S) URL.")
    }
    require(uri.isAbsolute && (uri.scheme.equals("http", true) || uri.scheme.equals("https", true)) &&
        !uri.host.isNullOrBlank() && uri.rawUserInfo == null && (uri.port == -1 || uri.port in 1..65535)
    ) { "Destination URL must be a valid absolute HTTP(S) URL without embedded credentials." }
}

class DeleteShortUrlUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(profileId: String, shortCode: String, domain: String? = null) {
        repository.delete(profileId, shortCode, domain)
    }
}

class GetShortUrlMetadataUseCase(private val repository: ShortUrlRepository) {
    suspend fun domains(profileId: String): List<ShlinkDomain> = repository.getDomains(profileId)
    suspend fun tags(profileId: String): List<String> = repository.getTags(profileId)
}

class GetShortUrlVisitStatsUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(profileId: String, shortCode: String, domain: String? = null): ShortUrlVisitStats =
        summarizeVisits(repository.getRecentVisits(profileId, shortCode, domain))
}

class GetWeeklyTopLinksUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(profileId: String): WeeklyTopLinksResult =
        repository.getWeeklyTopLinks(profileId)
}
