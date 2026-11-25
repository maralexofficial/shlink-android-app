package xyz.maralex.linkpilot.domain.shorturl

data class ShortUrl(
    val shortCode: String,
    val shortUrl: String,
    val longUrl: String,
    val dateCreated: String,
    val totalVisits: Long,
    val nonBotVisits: Long,
    val botVisits: Long,
    val tags: List<String>,
    val validSince: String?,
    val validUntil: String?,
    val maxVisits: Long?,
    val domain: String?,
    val title: String?,
    val crawlable: Boolean,
    val forwardQuery: Boolean,
    val hasRedirectRules: Boolean,
)

data class ShortUrlPagination(
    val currentPage: Int,
    val pagesCount: Int,
    val itemsPerPage: Int,
    val itemsInCurrentPage: Int,
    val totalItems: Int,
)

data class ShortUrlPage(
    val items: List<ShortUrl>,
    val pagination: ShortUrlPagination,
)

data class ShortUrlQuery(
    val page: Int = 1,
    val itemsPerPage: Int = 20,
    val searchTerm: String? = null,
    val tags: List<String> = emptyList(),
    val tagsMode: TagFilterMode = TagFilterMode.ANY,
    val domain: String? = null,
    val orderBy: String = "dateCreated-DESC",
)

enum class TagFilterMode { ANY, ALL }

data class ShortUrlDraft(
    val longUrl: String,
    val customSlug: String? = null,
    val domain: String? = null,
    val title: String? = null,
    val tags: List<String> = emptyList(),
)

data class ShortUrlUpdate(
    val longUrl: String? = null,
    val title: String? = null,
    val tags: List<String>? = null,
    val validSince: String? = null,
    val validUntil: String? = null,
    val maxVisits: Long? = null,
    val crawlable: Boolean? = null,
    val forwardQuery: Boolean? = null,
)

data class ShlinkDomain(
    val domain: String,
    val isDefault: Boolean,
)
