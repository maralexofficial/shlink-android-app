package xyz.maralex.linkpilot.domain.connection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ConnectionProfileValidatorTest {
    @Test
    fun normalizesHttpsServerUrlAndTrailingSlash() {
        assertEquals(
            "https://shlink.example.com/base",
            ConnectionProfileValidator.normalizeServerUrl("  https://shlink.example.com/base/  "),
        )
    }

    @Test
    fun rejectsServerHostWithoutDomainSuffix() {
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("https://shlink")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("https://bbbh")
        }
    }

    @Test
    fun acceptsServerHostWithDomainSuffix() {
        assertEquals(
            "https://shlink.example.com",
            ConnectionProfileValidator.normalizeServerUrl("https://shlink.example.com"),
        )
        assertEquals(
            "https://shlink.example",
            ConnectionProfileValidator.normalizeServerUrl("https://shlink.example"),
        )
    }

    @Test
    fun rejectsHttpServerUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("http://shlink.example.com")
        }
    }

    @Test
    fun rejectsCredentialsInServerUrl() {
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("https://user:pass@shlink.example.com")
        }
    }

    @Test
    fun rejectsQueryAndFragment() {
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("https://shlink.example.com?token=x")
        }
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("https://shlink.example.com#fragment")
        }
    }

    @Test
    fun rejectsRestApiPathToPreventDuplicateApiPrefix() {
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("https://shlink.example.com/rest/v3")
        }
    }

    @Test
    fun createsIndependentProfilesForSameServer() {
        val first = ConnectionProfileValidator.create("Admin", "https://shlink.example.com")
        val second = ConnectionProfileValidator.create("Read only", "https://shlink.example.com")

        assertEquals(first.serverUrl, second.serverUrl)
        assertNotEquals(first.id, second.id)
    }

    @Test
    fun rejectsVersionedRestApiBasePath() {
        assertThrows(IllegalArgumentException::class.java) {
            ConnectionProfileValidator.normalizeServerUrl("https://shlink.example.com/rest/v2")
        }
    }

    @Test
    fun trimsProfileName() {
        val profile = ConnectionProfileValidator.create("  Production  ", "https://shlink.example.com")
        assertEquals("Production", profile.name)
    }
}
