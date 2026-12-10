package xyz.maralex.linkpilot.ui

import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * In-app update check against a swappable update feed.
 *
 * The checker fetches one feed URL and parses the latest release from it.
 * The default feed is the public GitHub Releases API for this repository;
 * the URL is a single constant ([UpdateFeed.DEFAULT_URL]) so it can later
 * point at the maintainer's own update server without touching the app
 * logic. Until the repository is public the GitHub endpoint answers 404,
 * which is treated like any other failure: no update information, silently.
 *
 * The checker never throws and never crashes the app: any failure (no
 * network, non-200 response, malformed JSON, timeout, unparsable version)
 * results in [UpdateCheckResult.Unavailable].
 */
object UpdateFeed {
    /** Single swappable constant: GitHub Releases today, the own update server later. */
    const val DEFAULT_URL =
        "https://api.github.com/repos/maralexofficial/shlink-android-app/releases/latest"
}

/** Minimal semantic version: numeric major/minor/patch. */
data class SemanticVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<SemanticVersion> {
    override fun compareTo(other: SemanticVersion): Int =
        compareValuesBy(this, other, { it.major }, { it.minor }, { it.patch })

    override fun toString(): String = "$major.$minor.$patch"

    companion object {
        /**
         * Parses "1.2.3", "v1.2.3" and "1.2" (missing patch defaults to 0).
         * Returns null for anything else (empty, non-numeric parts, more
         * than three parts, suffixes such as "-beta").
         */
        fun parse(raw: String): SemanticVersion? {
            val cleaned = raw.trim().removePrefix("v").removePrefix("V")
            if (cleaned.isEmpty()) return null
            val parts = cleaned.split(".")
            if (parts.size > 3) return null
            val numbers = parts.map { part ->
                val number = part.toIntOrNull() ?: return null
                if (number < 0) return null
                number
            }
            return SemanticVersion(
                major = numbers.getOrElse(0) { 0 },
                minor = numbers.getOrElse(1) { 0 },
                patch = numbers.getOrElse(2) { 0 },
            )
        }
    }
}

/** Result of one update check. Failures are reported as [Unavailable], never thrown. */
sealed interface UpdateCheckResult {
    /** The feed was read and reports no newer version than the installed one. */
    data object NoUpdate : UpdateCheckResult

    /** The feed reports a newer release; [releaseUrl] is the page to open for it. */
    data class Available(val version: SemanticVersion, val releaseUrl: String) : UpdateCheckResult

    /** No usable feed answer (no network, 404, bad payload, timeout, ...). */
    data object Unavailable : UpdateCheckResult
}

/** One release as parsed from the feed: its version and its release page URL. */
data class ReleaseInfo(val version: SemanticVersion, val releaseUrl: String)

/** Reads the raw feed body for a URL, or null when it cannot be read (any reason). Never throws. */
fun interface UpdateFeedFetcher {
    fun fetch(url: String): String?
}

/** [UpdateFeedFetcher] backed by [HttpURLConnection]: no extra dependency. */
object HttpUrlConnectionFeedFetcher : UpdateFeedFetcher {
    const val CONNECT_TIMEOUT_MS = 5_000
    const val READ_TIMEOUT_MS = 5_000

    override fun fetch(url: String): String? = runCatching {
        val connection = URI(url).toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            // GitHub rejects API requests without a User-Agent.
            connection.setRequestProperty("User-Agent", "LinkPilot")
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.connect()
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}

/**
 * Checks the update feed for a release newer than [currentVersion]
 * (normally `BuildConfig.VERSION_NAME`).
 */
class UpdateChecker(
    private val feedUrl: String = UpdateFeed.DEFAULT_URL,
    private val currentVersion: String,
    private val fetcher: UpdateFeedFetcher = HttpUrlConnectionFeedFetcher,
) {
    /** Returns [UpdateCheckResult.Available] only for a newer release. Never throws. */
    suspend fun check(): UpdateCheckResult = withContext(Dispatchers.IO) {
        val body = runCatching { fetcher.fetch(feedUrl) }.getOrNull()
            ?: return@withContext UpdateCheckResult.Unavailable
        val release = parseReleaseJson(body)
            ?: return@withContext UpdateCheckResult.Unavailable
        val current = SemanticVersion.parse(currentVersion)
            ?: return@withContext UpdateCheckResult.Unavailable
        if (release.version > current) {
            UpdateCheckResult.Available(release.version, release.releaseUrl)
        } else {
            UpdateCheckResult.NoUpdate
        }
    }
}

/** Process-level guard: the update check runs at most once per app start. */
object UpdateCheckOnce {
    private val checked = AtomicBoolean(false)

    /** Returns true only for the first caller in this process. */
    fun tryMarkChecked(): Boolean = checked.compareAndSet(false, true)

    internal fun resetForTest() {
        checked.set(false)
    }
}

/**
 * Extracts `tag_name` and `html_url` from a release JSON payload and parses
 * the tag into a [SemanticVersion]. Only the "latest" release returned by
 * the feed is considered; draft/pre-release filtering is the feed's job.
 * Returns null when either field is missing or the tag is not a version.
 */
internal fun parseReleaseJson(json: String): ReleaseInfo? {
    val tag = extractJsonString(json, "tag_name") ?: return null
    val url = extractJsonString(json, "html_url") ?: return null
    if (url.isBlank()) return null
    val version = SemanticVersion.parse(tag) ?: return null
    return ReleaseInfo(version, url)
}

private fun extractJsonString(json: String, field: String): String? {
    val pattern = Regex("\"" + Regex.escape(field) + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*?)\"")
    val match = pattern.find(json) ?: return null
    return unescapeJsonString(match.groupValues[1])
}

private fun unescapeJsonString(raw: String): String {
    if (!raw.contains('\\')) return raw
    val out = StringBuilder(raw.length)
    var i = 0
    while (i < raw.length) {
        val c = raw[i]
        if (c != '\\' || i + 1 >= raw.length) {
            out.append(c)
            i++
            continue
        }
        when (val escaped = raw[i + 1]) {
            '"' -> {
                out.append('"')
                i += 2
            }
            '\\' -> {
                out.append('\\')
                i += 2
            }
            '/' -> {
                out.append('/')
                i += 2
            }
            'b' -> {
                out.append('\b')
                i += 2
            }
            'f' -> {
                out.append('\u000C')
                i += 2
            }
            'n' -> {
                out.append('\n')
                i += 2
            }
            'r' -> {
                out.append('\r')
                i += 2
            }
            't' -> {
                out.append('\t')
                i += 2
            }
            'u' -> {
                val hex = raw.substring(i + 2, minOf(i + 6, raw.length))
                val code = hex.takeIf { it.length == 4 }?.toIntOrNull(16)
                if (code != null) {
                    out.append(code.toChar())
                    i += 6
                } else {
                    out.append(escaped)
                    i += 2
                }
            }
            else -> {
                out.append(escaped)
                i += 2
            }
        }
    }
    return out.toString()
}
