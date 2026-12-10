package xyz.maralex.linkpilot.core.data.shorturl

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlDraft
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlQuery

class RetrofitShortUrlRepositoryTest {
    @Test
    fun listUsesProfileCredentialAndMapsPaginationAndItems() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"shortUrls":{"data":[{"shortCode":"abc","shortUrl":"https://s.test/abc","longUrl":"https://destination.test","dateCreated":"2026-01-01T00:00:00+00:00","visitsSummary":{"total":8,"nonBots":6,"bots":2},"tags":["news"],"domain":"s.test","meta":{"validSince":null,"validUntil":null,"maxVisits":null}}],"pagination":{"currentPage":2,"pagesCount":4,"itemsPerPage":20,"itemsInCurrentPage":1,"totalItems":61}}}""",
            ))

            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))
            val result = repository.list("profile-a", ShortUrlQuery(page = 2, searchTerm = "abc", tags = listOf("news"), domain = "s.test"))

            assertEquals(2, result.pagination.currentPage)
            assertEquals(4, result.pagination.pagesCount)
            assertEquals(61, result.pagination.totalItems)
            assertEquals("abc", result.items.single().shortCode)
            assertEquals(8L, result.items.single().totalVisits)
            assertEquals(listOf("news"), result.items.single().tags)

            val request = server.takeRequest()
            assertEquals("secret-a", request.getHeader("X-Api-Key"))
            assertEquals("application/json", request.getHeader("Accept"))
            assertTrue(request.path!!.contains("page=2"))
            assertTrue(request.path!!.contains("searchTerm=abc"))
            assertTrue(request.path!!.contains("tags%5B%5D=news"))
            assertTrue(request.path!!.contains("domain=s.test"))
        }
    }

    @Test
    fun reusesProfileScopedHttpClientAcrossRequests() = runBlocking {
        MockWebServer().use { server ->
            repeat(2) {
                server.enqueue(MockResponse().setResponseCode(200).setBody(
                    """{"shortUrls":{"data":[],"pagination":{"currentPage":1,"pagesCount":0,"itemsPerPage":20,"itemsInCurrentPage":0,"totalItems":0}}}""",
                ))
            }
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            repository.list("profile-a", ShortUrlQuery())
            repository.list("profile-a", ShortUrlQuery())

            val first = server.takeRequest()
            val second = server.takeRequest()
            assertEquals(0, first.sequenceNumber)
            assertEquals(1, second.sequenceNumber)
        }
    }

    @Test
    fun createSendsOnlySupportedDraftFieldsAndMapsResponse() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"shortCode":"custom","shortUrl":"https://s.test/custom","longUrl":"https://destination.test","dateCreated":"2026-01-01T00:00:00+00:00","visitsSummary":{"total":0,"nonBots":0,"bots":0},"tags":["one","two"],"domain":"s.test","title":"Example","meta":{}}""",
            ))

            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))
            val result = repository.create(
                "profile-a",
                ShortUrlDraft(
                    longUrl = " https://destination.test ",
                    customSlug = "custom",
                    domain = "s.test",
                    title = "Example",
                    tags = listOf("one", "two", "one"),
                ),
            )

            assertEquals("custom", result.shortCode)
            val request = server.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/rest/v3/short-urls", request.path)
            val body = request.body.readUtf8()
            assertTrue(body.contains("\"longUrl\":\"https://destination.test\""))
            assertTrue(body.contains("\"customSlug\":\"custom\""))
            assertTrue(body.contains("\"domain\":\"s.test\""))
            assertTrue(body.contains("\"tags\":[\"one\",\"two\"]"))
            assertFalse(body.contains("secret-a"))
        }
    }

    @Test
    fun doesNotFollowRedirectsOrForwardApiKeyToAnotherHost() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(302).setHeader("Location", "https://attacker.example/collect"))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            runCatching { repository.list("profile-a", ShortUrlQuery()) }

            assertEquals(1, server.requestCount)
            assertEquals("secret-a", server.takeRequest().getHeader("X-Api-Key"))
        }
    }

    @Test
    fun mapsProblemDetailsWithoutIncludingCredentialInException() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(
                MockResponse().setResponseCode(401)
                    .setHeader("Content-Type", "application/problem+json")
                    .setBody("""{"type":"https://example.test/auth","title":"Invalid key","detail":"secret-a is invalid","status":401}"""),
            )
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            val error = runCatching { repository.list("profile-a", ShortUrlQuery()) }.exceptionOrNull()

            assertTrue(error is ShlinkApiException)
            assertEquals(401, (error as ShlinkApiException).status)
            assertFalse(error.message.orEmpty().contains("secret-a"))
            assertFalse(error.detail.orEmpty().contains("secret-a"))
        }
    }

    @Test
    fun mapsHttpStatusesToTransportNeutralDomainFailureReasons() = runBlocking {
        MockWebServer().use { server ->
            val cases = listOf(
                401 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.AUTHENTICATION,
                403 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.PERMISSION_DENIED,
                404 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.NOT_FOUND,
                409 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.CONFLICT,
                422 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.REJECTED,
                429 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.RATE_LIMITED,
                503 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.SERVER,
                400 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.VALIDATION,
                418 to xyz.maralex.linkpilot.domain.shorturl.ShortUrlFailureReason.VALIDATION,
            )
            cases.forEach { (status, _) ->
                server.enqueue(MockResponse().setResponseCode(status).setBody("""{"title":"Request failed"}"""))
            }
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            cases.forEach { (status, expectedReason) ->
                val error = runCatching { repository.list("profile-a", ShortUrlQuery()) }.exceptionOrNull()
                assertTrue("Expected ShlinkApiException for HTTP $status", error is ShlinkApiException)
                assertEquals(expectedReason, (error as ShlinkApiException).reason)
            }
        }
    }

    @Test
    fun rejectsShortUrlResponseWhenRequiredVisitSummaryIsMissing() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"shortUrls":{"data":[{"shortCode":"abc","shortUrl":"https://s.test/abc","longUrl":"https://destination.test","dateCreated":"2026-01-01T00:00:00+00:00","tags":[],"meta":{}}],"pagination":{"currentPage":1,"pagesCount":1,"itemsPerPage":20,"itemsInCurrentPage":1,"totalItems":1}}}""",
            ))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))
            val error = runCatching { repository.list("profile-a", ShortUrlQuery()) }.exceptionOrNull()
            assertTrue(error != null)
            assertFalse(error is ShlinkApiException)
        }
    }

    @Test
    fun keepsHttpStatusAuthoritativeWhenProblemStatusDisagrees() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(401).setBody(
                """{"title":"Unauthorized","detail":"secret-a rejected","status":403}""",
            ))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))
            val error = runCatching { repository.list("profile-a", ShortUrlQuery()) }.exceptionOrNull()
            assertTrue(error is ShlinkApiException)
            assertEquals(401, (error as ShlinkApiException).status)
            assertEquals(403, error.problemStatus)
            assertFalse(error.detail.orEmpty().contains("secret-a"))
        }
    }

    @Test
    fun defaultDomainUsesServerSideDefaultFilterAndSinglePageRequest() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"shortUrls":{"data":[{"shortCode":"default","shortUrl":"https://s.test/default","longUrl":"https://destination.test","dateCreated":"2026-01-01T00:00:00+00:00","visitsSummary":{"total":0,"nonBots":0,"bots":0},"tags":[],"domain":null,"meta":{}}],"pagination":{"currentPage":2,"pagesCount":8,"itemsPerPage":20,"itemsInCurrentPage":1,"totalItems":141}}}""",
            ))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            val result = repository.list("profile-a", ShortUrlQuery(page = 2, domain = "DEFAULT"))

            assertEquals(2, result.pagination.currentPage)
            assertEquals(8, result.pagination.pagesCount)
            assertEquals(141, result.pagination.totalItems)
            assertEquals("default", result.items.single().shortCode)
            assertEquals(1, server.requestCount)
            assertTrue(server.takeRequest().path!!.contains("domain=DEFAULT"))
        }
    }

    @Test
    fun loadsAllTagPagesAndDeduplicatesInResponseOrder() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"tags":{"data":["alpha","shared"],"pagination":{"currentPage":1,"pagesCount":2,"itemsPerPage":100,"itemsInCurrentPage":2,"totalItems":3}}}""",
            ))
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"tags":{"data":["shared","beta"],"pagination":{"currentPage":2,"pagesCount":2,"itemsPerPage":100,"itemsInCurrentPage":2,"totalItems":3}}}""",
            ))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            val result = repository.getTags("profile-a")

            assertEquals(listOf("alpha", "shared", "beta"), result)
            assertTrue(server.takeRequest().path!!.contains("page=1"))
            assertTrue(server.takeRequest().path!!.contains("page=2"))
            assertEquals(2, server.requestCount)
        }
    }

    @Test
    fun getRecentVisitsStopsAfterWindowAndExcludesBots() = runBlocking {
        val recent = isoHoursAgo(1)
        val old = isoHoursAgo(24 * 30)
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"visits":{"data":[{"date":"$recent","referer":"https://referrer.test","userAgent":"TestAgent"},{"date":"$old","referer":null,"userAgent":"TestAgent"}],"pagination":{"currentPage":1,"pagesCount":2,"itemsPerPage":100,"itemsInCurrentPage":2,"totalItems":3}}}""",
            ))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            val result = repository.getRecentVisits("profile-a", "abc")

            assertEquals(listOf(recent), result.map { it.date })
            assertEquals("https://referrer.test", result.single().referer)
            assertEquals(1, server.requestCount)
            val path = server.takeRequest().path!!
            assertTrue(path.contains("excludeBots=true"))
            assertTrue(path.contains("short-urls/abc/visits"))
        }
    }

    @Test
    fun getRecentVisitsKeepsNewestVisitEvenWhenItIsOlderThanTheWindow() = runBlocking {
        val old = isoHoursAgo(24 * 30)
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"visits":{"data":[{"date":"$old","referer":null,"userAgent":"TestAgent"}],"pagination":{"currentPage":1,"pagesCount":1,"itemsPerPage":100,"itemsInCurrentPage":1,"totalItems":1}}}""",
            ))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            val result = repository.getRecentVisits("profile-a", "abc")

            assertEquals(listOf(old), result.map { it.date })
            assertEquals(1, server.requestCount)
        }
    }

    @Test
    fun getWeeklyTopLinksCountsNonOrphanVisitsPerShortCode() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(MockResponse().setResponseCode(200).setBody(
                """{"visits":{"data":[
                  {"date":"2026-12-10T10:00:00+00:00","referer":null,"userAgent":"A","shortUrl":{"shortCode":"abc","shortUrl":"https://s.test/abc","longUrl":"https://destination.test","title":"A link","domain":"s.test"}},
                  {"date":"2026-12-10T09:00:00+00:00","referer":null,"userAgent":"A","shortUrl":{"shortCode":"def","shortUrl":"https://s.test/def","longUrl":"https://destination.test","title":null,"domain":"s.test"}},
                  {"date":"2026-12-09T09:00:00+00:00","referer":null,"userAgent":"A","shortUrl":{"shortCode":"abc","shortUrl":"https://s.test/abc","longUrl":"https://destination.test","title":"A link","domain":"s.test"}},
                  {"date":"2026-12-09T08:00:00+00:00","referer":null,"userAgent":"A"},
                  {"date":"2026-12-08T08:00:00+00:00","referer":null,"userAgent":"A","shortUrl":{"shortCode":"abc","shortUrl":"https://s.test/abc","longUrl":"https://destination.test","title":"A link","domain":"s.test"}}
                ],"pagination":{"currentPage":1,"pagesCount":1,"itemsPerPage":100,"itemsInCurrentPage":5,"totalItems":5}}}""",
            ))
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            val result = repository.getWeeklyTopLinks("profile-a")

            assertEquals(listOf("abc", "def"), result.links.map { it.shortCode })
            assertEquals(listOf(3L, 1L), result.links.map { it.weeklyVisits })
            assertEquals("A link", result.links.first().title)
            assertEquals(4, result.visitsExamined)
            assertFalse(result.capped)
            val path = server.takeRequest().path!!
            assertTrue(path.contains("visits/non-orphan"))
            assertTrue(path.contains("startDate="))
            assertTrue(path.contains("endDate="))
            assertTrue(path.contains("excludeBots=true"))
        }
    }

    @Test
    fun getWeeklyTopLinksMarksCappedResultWhenPagesRemain() = runBlocking {
        MockWebServer().use { server ->
            repeat(10) { page ->
                server.enqueue(MockResponse().setResponseCode(200).setBody(
                    """{"visits":{"data":[{"date":"2026-12-10T10:00:00+00:00","referer":null,"userAgent":"A","shortUrl":{"shortCode":"abc","shortUrl":"https://s.test/abc","longUrl":"https://destination.test","title":null,"domain":"s.test"}}],"pagination":{"currentPage":${page + 1},"pagesCount":11,"itemsPerPage":100,"itemsInCurrentPage":1,"totalItems":11}}}""",
                ))
            }
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            val result = repository.getWeeklyTopLinks("profile-a")

            assertEquals(listOf("abc"), result.links.map { it.shortCode })
            assertEquals(listOf(10L), result.links.map { it.weeklyVisits })
            assertEquals(10, result.visitsExamined)
            assertTrue(result.capped)
            assertEquals(10, server.requestCount)
        }
    }

    private fun isoHoursAgo(hours: Long): String =
        DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
            Instant.now().minus(hours, ChronoUnit.HOURS).atOffset(ZoneOffset.UTC),
        )

    @Test
    fun invalidatingProfileDropsItsCachedHttpClient() = runBlocking {
        MockWebServer().use { server ->
            repeat(2) {
                server.enqueue(MockResponse().setResponseCode(200).setBody(
                    """{"shortUrls":{"data":[],"pagination":{"currentPage":1,"pagesCount":0,"itemsPerPage":20,"itemsInCurrentPage":0,"totalItems":0}}}""",
                ))
            }
            val repository = RetrofitShortUrlRepository(FakeProfiles(server, "profile-a", "secret-a"))

            repository.list("profile-a", ShortUrlQuery())
            repository.invalidateProfile("profile-a")
            repository.list("profile-a", ShortUrlQuery())

            assertEquals(0, server.takeRequest().sequenceNumber)
            assertEquals(0, server.takeRequest().sequenceNumber)
        }
    }

    private class FakeProfiles(
        private val server: MockWebServer,
        private val id: String,
        private val key: String,
    ) : ConnectionProfileRepository {
        override suspend fun getProfiles() = listOf(profile)
        override suspend fun getProfile(profileId: String): ConnectionProfile? = profile.takeIf { profileId == id }
        override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) = Unit
        override suspend fun deleteProfile(profileId: String) = Unit
        override suspend fun getActiveProfileId(): String? = id
        override suspend fun setActiveProfile(profileId: String?) = Unit
        override suspend fun getApiKey(profileId: String): String? = key.takeIf { profileId == id }

        private val profile = ConnectionProfile(id, "Test", server.url("/").toString().trimEnd('/'))
    }
}
