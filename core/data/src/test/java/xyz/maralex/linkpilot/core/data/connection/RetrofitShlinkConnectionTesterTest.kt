package xyz.maralex.linkpilot.core.data.connection

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult

class RetrofitShlinkConnectionTesterTest {
    @Test
    fun sendsApiKeyAndJsonAcceptHeaderToShlinkV3Endpoint() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
            server.enqueue(MockResponse().setResponseCode(200).setBody("{\"shortUrls\":{}}"))

            val result = RetrofitShlinkConnectionTester().test(
                profile(server),
                "test-api-key",
            )

            assertEquals(ConnectionTestResult.Connected, result)
            val healthRequest = server.takeRequest()
            val apiRequest = server.takeRequest()
            assertEquals("/rest/health", healthRequest.path)
            assertEquals(null, healthRequest.getHeader("X-Api-Key"))
            assertEquals("/rest/v3/short-urls?itemsPerPage=1", apiRequest.path)
            assertEquals("test-api-key", apiRequest.getHeader("X-Api-Key"))
            assertEquals("application/json", apiRequest.getHeader("Accept"))
        }
    }

    @Test
    fun mapsUnauthorizedResponseWithoutExposingCredential() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody("{}"))
            server.enqueue(
                MockResponse()
                    .setResponseCode(401)
                    .setHeader("Content-Type", "application/problem+json")
                    .setBody("""{"title":"Invalid API key","detail":"Invalid credential","status":401}"""),
            )

            val result = RetrofitShlinkConnectionTester().test(profile(server), "private-key")

            assertEquals(ConnectionTestResult.Unauthorized, result)
            assertFalse(result.toString().contains("private-key"))
        }
    }

    @Test
    fun doesNotFollowRedirectsFromConfiguredServer() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse()
                    .setResponseCode(302)
                    .setHeader("Location", "https://attacker.example/collect"),
            )

            val result = RetrofitShlinkConnectionTester().test(profile(server), "private-key")

            assertEquals(ConnectionTestResult.Unreachable, result)
            assertEquals("/rest/health", server.takeRequest().path)
            assertEquals(1, server.requestCount)
        }
    }

    private fun profile(server: MockWebServer) = ConnectionProfile(
        id = "test-profile",
        name = "Test",
        serverUrl = server.url("/").toString().trimEnd('/'),
    )
}
