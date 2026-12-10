package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocaleStrings

/**
 * Phase 2 feedback contract. This file is the single owner of the feedback
 * type; Phases 3 (copy actions) and 4 (QR share) emit the same type, they
 * only add new message keys (see NOTES.md for the reserved keys).
 *
 * A ViewModel never carries a user-facing string: it emits a locale key and
 * the UI resolves it via [LocaleStrings] at display time, so the message
 * follows the language active when it is shown. [AppFeedback.Message.isError]
 * marks failure feedback; it is carried on the event (a future step may tint
 * the snackbar for errors) and the error itself stays in the existing
 * `ShortUrlsUiState.error` string state, which this phase does not touch.
 */
sealed interface AppFeedback {
    data class Message(val messageKey: String, val isError: Boolean = false) : AppFeedback

    /**
     * A newer app release is available. Carries the version to display and
     * the release page URL the snackbar action opens; the shell handles
     * the action, the version is substituted into the message on resolve.
     */
    data class UpdateAvailable(val version: String, val releaseUrl: String) : AppFeedback
}

/** Resolves the feedback to the user-facing string for the active locale. */
fun AppFeedback.resolve(strings: LocaleStrings): String = when (this) {
    is AppFeedback.Message -> strings[messageKey]
    is AppFeedback.UpdateAvailable ->
        strings["feedback.updateAvailable"].replace("{version}", version)
}

/**
 * Maps a stable short-URL error code (see the `when` in `ShortUrlsScreen`) to
 * its locale key for the global [AlertBanner] in [MainNavigationShell].
 * Codes this phase does not know about (e.g. "PROFILE_CHANGED",
 * "METADATA_FAILED", "LOAD_FAILED") fall back to the generic load error.
 * ShortUrlsScreen keeps its own inline mapping for now — its retry Card stays
 * the retry location — a later cleanup can switch it to this helper.
 */
internal fun shortUrlErrorMessageKey(error: String?): String? = when (error) {
    null -> null
    "NO_ACTIVE_PROFILE" -> "short_urls.noProfileError"
    "DETAIL_FAILED" -> "short_urls.detailError"
    "DELETE_FAILED" -> "short_urls.deleteError"
    "SAVE_FAILED" -> "short_urls.saveError"
    "AUTH_FAILED" -> "short_urls.authError"
    "PERMISSION_DENIED" -> "short_urls.permissionError"
    "RESOURCE_NOT_FOUND" -> "short_urls.notFoundError"
    "CONFLICT" -> "short_urls.conflictError"
    "OPERATION_REJECTED" -> "short_urls.rejectedError"
    "RATE_LIMITED" -> "short_urls.rateLimitError"
    "SERVER_ERROR" -> "short_urls.serverError"
    "VALIDATION_FAILED" -> "short_urls.validationError"
    else -> "short_urls.genericLoadError"
}
