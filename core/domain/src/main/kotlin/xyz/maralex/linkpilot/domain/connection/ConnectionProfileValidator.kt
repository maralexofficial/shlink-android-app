package xyz.maralex.linkpilot.domain.connection

import java.net.URI
import java.util.UUID

object ConnectionProfileValidator {
    fun create(name: String, serverUrl: String): ConnectionProfile {
        return ConnectionProfile(
            id = UUID.randomUUID().toString(),
            name = normalizeName(name),
            serverUrl = normalizeServerUrl(serverUrl),
        )
    }

    fun update(existing: ConnectionProfile, name: String, serverUrl: String): ConnectionProfile =
        existing.copy(
            name = normalizeName(name),
            serverUrl = normalizeServerUrl(serverUrl),
        )

    fun normalizeName(value: String): String {
        val normalized = value.trim()
        require(normalized.isNotEmpty()) { "Profile name must not be empty." }
        require(normalized.length <= 80) { "Profile name must not exceed 80 characters." }
        return normalized
    }

    fun normalizeServerUrl(value: String): String {
        val candidate = value.trim()
        require(candidate.isNotEmpty()) { "Server URL must not be empty." }

        val uri = try {
            URI(candidate).normalize()
        } catch (_: Exception) {
            throw IllegalArgumentException("Server URL is invalid.")
        }

        require(uri.scheme.equals("https", ignoreCase = true)) {
            "Server URL must use HTTPS."
        }
        require(!uri.host.isNullOrBlank()) { "Server URL must contain a valid host." }
        require(uri.rawUserInfo == null) { "Server URL must not contain credentials." }
        require(uri.rawQuery == null && uri.rawFragment == null) {
            "Server URL must not contain a query or fragment."
        }
        require(uri.port == -1 || uri.port in 1..65535) { "Server URL port is invalid." }

        val path = uri.rawPath.orEmpty().trimEnd('/')
        require(!path.endsWith("/rest", ignoreCase = true) &&
            !Regex("/rest/v\\d+$", RegexOption.IGNORE_CASE).containsMatchIn(path)
        ) {
            "Enter the server base URL without the Shlink REST API path."
        }

        return uri.toASCIIString()
            .replaceFirst(Regex("^https:", RegexOption.IGNORE_CASE), "https:")
            .trimEnd('/')
    }
}
