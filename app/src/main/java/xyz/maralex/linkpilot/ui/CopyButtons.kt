package xyz.maralex.linkpilot.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

/**
 * Copy button that copies [text] to the clipboard and reports back via [onFeedback].
 *
 * Intended for the detail screen (Phase 1): call it once per URL row with the
 * matching feedback key (`feedback.copiedShortUrl` / `feedback.copiedLongUrl`).
 * [label] is the clipboard label (e.g. "short-url" / "long-url") and doubles as
 * the accessibility description unless [contentDescription] is given.
 *
 * DEPENDENCY NOTE: [Icons.Outlined.ContentCopy] lives in
 * `androidx.compose.material:material-icons-extended`, which is NOT a dependency
 * at HEAD (see gradle/libs.versions.toml). Add it before merging this file:
 * ```
 * // gradle/libs.versions.toml [libraries]
 * androidx-compose-material-icons-extended = { group = "androidx.compose.material", name = "material-icons-extended" }
 * // app/build.gradle.kts dependencies
 * implementation(libs.androidx.compose.material.icons.extended)
 * ```
 * The version is managed by the Compose BOM; no version entry is needed.
 */
@Composable
fun CopyIconButton(
    text: String,
    label: String,
    feedbackMessageKey: String,
    onFeedback: (AppFeedback) -> Unit = {},
    contentDescription: String = label,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    CopyIconButton(
        onClick = {
            copyToClipboard(context, text, label)
            onFeedback(AppFeedback.Message(feedbackMessageKey))
        },
        contentDescription = contentDescription,
        modifier = modifier,
    )
}

/**
 * Icon-only copy button that delegates the copy action to [onClick].
 * Used by [ShortUrlCard] and [ShortUrlListItem]: they only expose
 * `onCopyShortUrl: (String) -> Unit`, and the parent (ShortUrlsScreen) owns the
 * actual clipboard write plus feedback, so the row stays testable and free of
 * clipboard/feedback wiring.
 */
@Composable
fun CopyIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    IconButton(onClick = onClick, modifier = modifier) {
        Icon(
            imageVector = Icons.Outlined.ContentCopy,
            contentDescription = contentDescription,
        )
    }
}
