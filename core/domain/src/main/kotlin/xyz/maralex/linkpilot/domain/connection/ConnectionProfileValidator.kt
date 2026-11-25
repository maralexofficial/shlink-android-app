package xyz.maralex.linkpilot.domain.connection

import java.net.URI
import java.util.UUID

object ConnectionProfileValidator {
    fun create(name: String, serverUrl: String): ConnectionProfile {
        val normalizedName = name.trim()
        require(normalizedName.isNotEmpty()) { "Profile name must not be empty." }
        require(normalizedName.length <= 80) { "Profile name must not exceed 80 characters." }

        return ConnectionProfile(
            id = UUID.randomUUID().toString(),
            name = normalizedName,
            serverUrl = normalizeServerUrl(serverUrl),
        )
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
            !path.endsWith("/rest/v3", ignoreCase = true)
        ) {
            "Enter the server base URL without the Shlink REST API path."
        }

        return URI(
            "https",
            null,
            uri.host,
            uri.port,
            path.ifEmpty { null },
            null,
            null,
        ).toASCIIString().trimEnd('/')
    }
}
