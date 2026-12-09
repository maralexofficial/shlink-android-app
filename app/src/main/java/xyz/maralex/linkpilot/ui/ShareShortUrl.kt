package xyz.maralex.linkpilot.ui

import android.content.Context
import android.content.Intent

/**
 * Shares a short URL with the Android system share sheet.
 *
 * Plain `ACTION_SEND` with `text/plain`; no new permissions and no
 * dependency on any share target. The chooser title is left to the system
 * (null) on purpose: this is a non-composable helper and the app's locale
 * strings are not reachable here. The call site owns the button label
 * (`share.title`) and any feedback (`feedback.sharedShortUrl`).
 */
fun shareShortUrl(context: Context, shortUrl: String) {
    if (shortUrl.isBlank()) return
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shortUrl)
    }
    context.startActivity(Intent.createChooser(sendIntent, null))
}
