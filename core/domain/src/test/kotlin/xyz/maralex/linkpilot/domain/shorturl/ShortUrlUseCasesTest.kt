package xyz.maralex.linkpilot.domain.shorturl

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ShortUrlUseCasesTest {
    private val repository = RecordingRepository()

    @Test
    fun createAcceptsAbsoluteHttpAndHttpsUrls() = runBlocking {
        val useCase = CreateShortUrlUseCase(repository)

        useCase("profile-a", ShortUrlDraft(longUrl = " https://destination.example/path "))
        assertEquals("https://destination.example/path", repository.createdDraft?.longUrl)

        useCase("profile-a", ShortUrlDraft(longUrl = "http://destination.example/path"))
        assertEquals("http://destination.example/path", repository.createdDraft?.longUrl)
    }

    @Test
    fun createRejectsRelativeNonHttpAndCredentialBearingUrls() {
        val useCase = CreateShortUrlUseCase(repository)
        val invalidUrls = listOf(
            "",
            "   ",
            "/relative/path",
            "ftp://destination.example/file",
            "https:///missing-host",
            "https://user:password@destination.example/path",
        )

        invalidUrls.forEach { value ->
            assertThrows(IllegalArgumentException::class.java) {
                runBlocking { useCase("profile-a", ShortUrlDraft(longUrl = value)) }
            }
        }
    }

    @Test
    fun updateValidatesDestinationAndRequiresAtLeastOneField() {
        val useCase = UpdateShortUrlUseCase(repository)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                useCase("profile-a", "abc", ShortUrlUpdate(longUrl = "javascript:alert(1)"))
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { useCase("profile-a", "abc", ShortUrlUpdate()) }
        }
    }

    @Test
    fun updateTrimsValidatedDestinationBeforeCallingRepository() = runBlocking {
        val useCase = UpdateShortUrlUseCase(repository)

        useCase(
            "profile-a",
            "abc",
            ShortUrlUpdate(longUrl = "  https://destination.example/path  "),
        )

        assertEquals("https://destination.example/path", repository.updatedUpdate?.longUrl)
    }

    @Test
    fun createAndUpdateRejectInvalidPorts() {
        val invalidUrl = "https://destination.example:70000/path"
        val create = CreateShortUrlUseCase(repository)
        val update = UpdateShortUrlUseCase(repository)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { create("profile-a", ShortUrlDraft(longUrl = invalidUrl)) }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { update("profile-a", "abc", ShortUrlUpdate(longUrl = invalidUrl)) }
        }
    }

    @Test
    fun createRejectsBlankTagsAndSlugs() {
        val useCase = CreateShortUrlUseCase(repository)

        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                useCase("profile-a", ShortUrlDraft(longUrl = "https://destination.example", customSlug = " "))
            }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                useCase("profile-a", ShortUrlDraft(longUrl = "https://destination.example", tags = listOf("valid", " ")))
            }
        }
    }

    private class RecordingRepository : ShortUrlRepository {
        var createdDraft: ShortUrlDraft? = null
        var updatedUpdate: ShortUrlUpdate? = null
        override suspend fun list(profileId: String, query: ShortUrlQuery) = error("Not used")
        override suspend fun get(profileId: String, shortCode: String, domain: String?) = error("Not used")
        override suspend fun create(profileId: String, draft: ShortUrlDraft): ShortUrl {
            createdDraft = draft
            return sampleShortUrl
        }
        override suspend fun update(profileId: String, shortCode: String, update: ShortUrlUpdate, domain: String?): ShortUrl {
            updatedUpdate = update
            return sampleShortUrl
        }
        override suspend fun delete(profileId: String, shortCode: String, domain: String?) = Unit
        override suspend fun getDomains(profileId: String) = emptyList<ShlinkDomain>()
        override suspend fun getTags(profileId: String) = emptyList<String>()
        override suspend fun getRecentVisits(profileId: String, shortCode: String, domain: String?) = error("Not used")
        override suspend fun getWeeklyTopLinks(profileId: String) = error("Not used")
    }

    companion object {
        private val sampleShortUrl = ShortUrl(
            shortCode = "abc",
            shortUrl = "https://s.example/abc",
            longUrl = "https://destination.example",
            dateCreated = "2026-01-01T00:00:00Z",
            totalVisits = 0,
            nonBotVisits = 0,
            botVisits = 0,
            tags = emptyList(),
            validSince = null,
            validUntil = null,
            maxVisits = null,
            domain = null,
            title = null,
            crawlable = false,
            forwardQuery = false,
            hasRedirectRules = false,
        )
    }
}
