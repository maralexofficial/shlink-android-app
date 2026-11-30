package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.domain.shorturl.ShortUrlException
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason

/**
 * Maps transport-neutral domain failures to stable presentation resource keys.
 */
internal object ShortUrlUiErrorMapper {
    fun map(exception: Exception, fallback: String): String = when (exception) {
        is ShortUrlException -> when (exception.reason) {
            ShortUrlFailureReason.AUTHENTICATION -> "AUTH_FAILED"
            ShortUrlFailureReason.PERMISSION_DENIED -> "PERMISSION_DENIED"
            ShortUrlFailureReason.NOT_FOUND -> "RESOURCE_NOT_FOUND"
            ShortUrlFailureReason.CONFLICT -> "CONFLICT"
            ShortUrlFailureReason.REJECTED -> "OPERATION_REJECTED"
            ShortUrlFailureReason.RATE_LIMITED -> "RATE_LIMITED"
            ShortUrlFailureReason.SERVER -> "SERVER_ERROR"
            ShortUrlFailureReason.VALIDATION -> "VALIDATION_FAILED"
            ShortUrlFailureReason.UNKNOWN -> fallback
        }
        else -> fallback
    }
}
