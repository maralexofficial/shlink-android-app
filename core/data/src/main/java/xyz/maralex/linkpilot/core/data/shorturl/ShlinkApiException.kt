package xyz.maralex.linkpilot.core.data.shorturl

import xyz.maralex.linkpilot.domain.shorturl.ShortUrlException
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason

class ShlinkApiException(
    val status: Int,
    val problemType: String?,
    val title: String?,
    val detail: String?,
    val invalidElements: List<String>,
    val problemStatus: Int?,
) : ShortUrlException(status.toFailureReason(), title ?: "Shlink request failed.")

internal fun Int.toFailureReason(): ShortUrlFailureReason = when (this) {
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
