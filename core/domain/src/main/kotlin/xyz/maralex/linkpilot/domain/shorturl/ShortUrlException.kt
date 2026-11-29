package xyz.maralex.linkpilot.domain.shorturl

/**
 * Transport-independent classification of failures returned by the short-URL domain.
 *
 * The presentation layer can map these stable categories to user-facing messages without
 * depending on HTTP status codes or a concrete data implementation.
 */
enum class ShortUrlFailureReason {
    AUTHENTICATION,
    PERMISSION_DENIED,
    NOT_FOUND,
    CONFLICT,
    REJECTED,
    RATE_LIMITED,
    SERVER,
    VALIDATION,
    UNKNOWN,
}

open class ShortUrlException(
    val reason: ShortUrlFailureReason,
    message: String? = null,
) : Exception(message ?: "The short-URL operation failed.")
