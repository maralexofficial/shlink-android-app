package xyz.maralex.linkpilot.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context

/**
 * Copies [text] to the system clipboard under [label].
 *
 * Uses the platform [ClipboardManager] directly; no extra permission is needed.
 * On Android 13+ the system shows its own "copied" confirmation, so callers
 * should still emit their own [AppFeedback] as well (see [CopyIconButton]):
 * the system toast is transient and locale-dependent, the app feedback is not.
 */
fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboardManager =
        context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboardManager.setPrimaryClip(ClipData.newPlainText(label, text))
}
