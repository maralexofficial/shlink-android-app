package xyz.maralex.linkpilot.domain.shorturl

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
        require(draft.longUrl.isNotBlank()) { "Destination URL is required." }
        require(draft.customSlug == null || draft.customSlug.isNotBlank()) { "Custom slug cannot be blank." }
        return repository.create(profileId, draft)
    }
}

class UpdateShortUrlUseCase(private val repository: ShortUrlRepository) {
    suspend operator fun invoke(
        profileId: String,
        shortCode: String,
        update: ShortUrlUpdate,
        domain: String? = null,
    ): ShortUrl = repository.update(profileId, shortCode, update, domain)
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
