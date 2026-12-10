package xyz.maralex.linkpilot.ui

/**
 * Extracts the first http(s) URL from text shared into the app (e.g. from a
 * browser's share menu). Shared text usually contains more than a bare URL
 * ("Check this out: https://example.com/page"), so the first URL is picked
 * out and trailing prose punctuation is stripped.
 *
 * Pure and dependency-free so it is unit-testable without Android.
 */
object SharedUrlExtractor {
    private val URL_PATTERN = Regex("https?://[^\\s<>\"']+")

    /** Characters that are prose punctuation after a pasted URL, not part of it. */
    private const val TRAILING_PUNCTUATION = ".,;:!?)]}\"'"

    /**
     * Returns the first http(s) URL in [text], or null when the text contains
     * none. A bare scheme ("https://") without a host is not a URL.
     */
    fun extractFirstUrl(text: String?): String? {
        if (text.isNullOrBlank()) return null
        val raw = URL_PATTERN.find(text)?.value ?: return null
        val trimmed = raw.trimEnd(*TRAILING_PUNCTUATION.toCharArray())
        return trimmed.takeIf { it.substringAfter("://", "").isNotBlank() }
    }
}
