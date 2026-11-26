package xyz.maralex.linkpilot.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.connection.GetConnectionProfilesUseCase
import xyz.maralex.linkpilot.domain.shorturl.*

@OptIn(ExperimentalCoroutinesApi::class)
class ShortUrlsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var profiles: FakeProfiles
    private lateinit var repository: FakeShortUrls
    private lateinit var viewModel: ShortUrlsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        profiles = FakeProfiles()
        repository = FakeShortUrls()
        viewModel = ShortUrlsViewModel(
            GetConnectionProfilesUseCase(profiles),
            ListShortUrlsUseCase(repository),
            GetShortUrlUseCase(repository),
            CreateShortUrlUseCase(repository),
            UpdateShortUrlUseCase(repository),
            DeleteShortUrlUseCase(repository),
            GetShortUrlMetadataUseCase(repository),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun listIsBoundToActiveProfileAndUsesRequestedPage() = runTest(dispatcher) {
        viewModel.load(3)
        advanceUntilIdle()

        assertEquals("profile-a", repository.lastProfileId)
        assertEquals(3, repository.lastQuery?.page)
        assertEquals("profile-a", viewModel.state.value.profileId)
        assertEquals(1, viewModel.state.value.items.size)
        assertEquals(false, viewModel.state.value.loading)
    }

    @Test
    fun defaultDomainFilterIncludesShortUrlsWithoutExplicitDomain() = runTest(dispatcher) {
        repository.domains = listOf(ShlinkDomain("s.example", isDefault = true))
        repository.allItems = listOf(
            shortUrl("default").copy(domain = null),
            shortUrl("custom").copy(domain = "other.example"),
        )

        viewModel.loadMetadata()
        advanceUntilIdle()
        viewModel.filterDomain("s.example")
        advanceUntilIdle()

        assertEquals(null, repository.lastQuery?.domain)
        assertEquals(listOf("default"), viewModel.state.value.items.map { it.shortCode })
        assertEquals(1, viewModel.state.value.totalItems)
    }

    @Test
    fun lateResponseFromPreviousProfileIsNotPublished() = runTest(dispatcher) {
        val gate = CompletableDeferred<ShortUrlPage>()
        repository.nextPage = gate
        viewModel.load()
        runCurrent()

        profiles.activeId = "profile-b"
        gate.complete(page("stale"))
        advanceUntilIdle()

        assertEquals("current", viewModel.state.value.items.single().shortCode)
        assertEquals("profile-b", repository.lastProfileId)
        assertEquals("profile-b", viewModel.state.value.profileId)
    }

    private class FakeProfiles : ConnectionProfileRepository {
        var activeId: String? = "profile-a"
        private val all = listOf(
            ConnectionProfile("profile-a", "A", "https://a.example"),
            ConnectionProfile("profile-b", "B", "https://b.example"),
        )
        override suspend fun getProfiles() = all
        override suspend fun getProfile(profileId: String) = all.firstOrNull { it.id == profileId }
        override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) = Unit
        override suspend fun deleteProfile(profileId: String) = Unit
        override suspend fun getActiveProfileId() = activeId
        override suspend fun setActiveProfile(profileId: String?) { activeId = profileId }
        override suspend fun getApiKey(profileId: String): String? = "test"
    }

    private class FakeShortUrls : ShortUrlRepository {
        var lastProfileId: String? = null
        var lastQuery: ShortUrlQuery? = null
        var nextPage: CompletableDeferred<ShortUrlPage>? = null
        var domains: List<ShlinkDomain> = emptyList()
        var allItems: List<ShortUrl> = emptyList()

        override suspend fun list(profileId: String, query: ShortUrlQuery): ShortUrlPage {
            lastProfileId = profileId
            lastQuery = query
            val pending = nextPage
            nextPage = null
            if (pending != null) return pending.await()
            if (allItems.isNotEmpty()) {
                val items = allItems.drop((query.page - 1) * query.itemsPerPage).take(query.itemsPerPage)
                val pages = (allItems.size + query.itemsPerPage - 1) / query.itemsPerPage
                return ShortUrlPage(
                    items = items,
                    pagination = ShortUrlPagination(query.page, pages, query.itemsPerPage, items.size, allItems.size),
                )
            }
            return page("current")
        }
        override suspend fun get(profileId: String, shortCode: String, domain: String?) = shortUrl(shortCode)
        override suspend fun create(profileId: String, draft: ShortUrlDraft) = shortUrl("created")
        override suspend fun update(profileId: String, shortCode: String, update: ShortUrlUpdate, domain: String?) = shortUrl(shortCode)
        override suspend fun delete(profileId: String, shortCode: String, domain: String?) = Unit
        override suspend fun getDomains(profileId: String) = domains
        override suspend fun getTags(profileId: String) = emptyList<String>()
    }

    companion object {
        private fun shortUrl(code: String) = ShortUrl(
            shortCode = code,
            shortUrl = "https://s.example/$code",
            longUrl = "https://destination.example",
            dateCreated = "2026-01-01T00:00:00+00:00",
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

        private fun page(code: String) = ShortUrlPage(
            items = listOf(shortUrl(code)),
            pagination = ShortUrlPagination(1, 1, 20, 1, 1),
        )
    }
}
