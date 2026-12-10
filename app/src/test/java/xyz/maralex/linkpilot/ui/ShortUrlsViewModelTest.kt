package xyz.maralex.linkpilot.ui

import kotlinx.coroutines.CompletableDeferred
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.connection.GetConnectionProfilesUseCase
import xyz.maralex.linkpilot.domain.shorturl.*

private suspend fun awaitIgnoringCancellation(
    deferred: CompletableDeferred<ShortUrlPage>,
): ShortUrlPage = suspendCoroutine { continuation ->
    deferred.invokeOnCompletion { cause ->
        if (cause == null) {
            continuation.resume(deferred.getCompleted())
        } else {
            continuation.resumeWithException(cause)
        }
    }
}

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
            GetShortUrlVisitStatsUseCase(repository),
            GetWeeklyTopLinksUseCase(repository),
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun rapidSearchInputIsDebouncedToTheLatestQuery() = runTest(dispatcher) {
        viewModel.search("l")
        advanceTimeBy(200)
        viewModel.search("li")
        advanceTimeBy(200)
        viewModel.search("link")
        advanceTimeBy(349)

        assertEquals(0, repository.listCalls)
        assertEquals("link", viewModel.state.value.searchTerm)

        advanceTimeBy(1)
        advanceUntilIdle()

        assertEquals(1, repository.listCalls)
        assertEquals("link", repository.lastQuery?.searchTerm)
    }

    @Test
    fun listUsesNewestFirstByDefault() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()

        assertEquals(ShortUrlSort.NEWEST, viewModel.state.value.sortOrder)
        assertEquals("dateCreated-DESC", repository.lastQuery?.orderBy)
    }

    @Test
    fun setSortOrderReloadsListFromPageOneWithServerOrderBy() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()
        val callsBefore = repository.listCalls

        viewModel.setSortOrder(ShortUrlSort.MOST_VISITED)
        advanceUntilIdle()

        assertEquals(ShortUrlSort.MOST_VISITED, viewModel.state.value.sortOrder)
        assertEquals("visits-DESC", repository.lastQuery?.orderBy)
        assertEquals(1, repository.lastQuery?.page)
        assertEquals(callsBefore + 1, repository.listCalls)
    }

    @Test
    fun setSortOrderWithSameOrderDoesNotReload() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()
        val callsBefore = repository.listCalls

        viewModel.setSortOrder(ShortUrlSort.NEWEST)
        advanceUntilIdle()

        assertEquals(callsBefore, repository.listCalls)
        assertEquals("dateCreated-DESC", repository.lastQuery?.orderBy)
    }

    @Test
    fun hasActiveSearchOrFilterReflectsSearchAndFilters() = runTest(dispatcher) {
        assertFalse(viewModel.state.value.hasActiveSearchOrFilter)

        viewModel.search("link")
        assertTrue(viewModel.state.value.hasActiveSearchOrFilter)

        viewModel.search("")
        assertFalse(viewModel.state.value.hasActiveSearchOrFilter)

        viewModel.filterTags(listOf("news"))
        assertTrue(viewModel.state.value.hasActiveSearchOrFilter)

        viewModel.filterTags(emptyList())
        assertFalse(viewModel.state.value.hasActiveSearchOrFilter)
        advanceUntilIdle()
    }

    @Test
    fun mapsTransportNeutralDomainFailuresToStableUiErrors() = runTest(dispatcher) {
        val cases = listOf(
            ShortUrlFailureReason.AUTHENTICATION to "AUTH_FAILED",
            ShortUrlFailureReason.PERMISSION_DENIED to "PERMISSION_DENIED",
            ShortUrlFailureReason.NOT_FOUND to "RESOURCE_NOT_FOUND",
            ShortUrlFailureReason.CONFLICT to "CONFLICT",
            ShortUrlFailureReason.REJECTED to "OPERATION_REJECTED",
            ShortUrlFailureReason.RATE_LIMITED to "RATE_LIMITED",
            ShortUrlFailureReason.SERVER to "SERVER_ERROR",
            ShortUrlFailureReason.VALIDATION to "VALIDATION_FAILED",
            ShortUrlFailureReason.UNKNOWN to "LOAD_FAILED",
        )

        cases.forEach { (reason, expectedError) ->
            repository.nextListFailure = ShortUrlException(reason)
            viewModel.load()
            advanceUntilIdle()
            assertEquals(expectedError, viewModel.state.value.error)
        }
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
    fun configurablePageSizeIsUsedForServerPaginationAndReloadsFromFirstPage() = runTest(dispatcher) {
        viewModel.load(3)
        advanceUntilIdle()
        assertEquals(3, repository.lastQuery?.page)

        viewModel.setItemsPerPage(50)
        advanceUntilIdle()

        assertEquals(50, repository.lastQuery?.itemsPerPage)
        assertEquals(1, repository.lastQuery?.page)
        assertEquals(50, viewModel.state.value.itemsPerPage)
    }

    @Test
    fun unsupportedPageSizeFallsBackToTwenty() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()
        viewModel.setItemsPerPage(25)
        advanceUntilIdle()

        assertEquals(20, repository.lastQuery?.itemsPerPage)
        assertEquals(20, viewModel.state.value.itemsPerPage)
    }

    @Test
    fun concurrentCreateUpdateAndDeleteAreIgnoredWhileWriteIsInFlight() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        repository.mutationGate = gate

        viewModel.create(ShortUrlDraft(longUrl = "https://destination.example/new"))
        runCurrent()
        assertEquals(1, repository.createCalls)
        assertEquals(true, viewModel.state.value.saving)

        viewModel.update("current", null, ShortUrlUpdate(title = "Updated"))
        viewModel.delete(shortUrl("current"))
        runCurrent()

        assertEquals(1, repository.createCalls)
        assertEquals(0, repository.updateCalls)
        assertEquals(0, repository.deleteCalls)
        assertEquals(false, repository.mutationCancelled)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(1, repository.createCalls)
        assertEquals(0, repository.updateCalls)
        assertEquals(0, repository.deleteCalls)
        assertEquals(false, viewModel.state.value.saving)
    }

    @Test
    fun failedMutationReleasesWriteLockAndAllowsRetry() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()
        repository.failNextMutation = true

        viewModel.create(ShortUrlDraft(longUrl = "https://destination.example/new"))
        advanceUntilIdle()

        assertEquals(false, viewModel.state.value.saving)
        assertEquals("SAVE_FAILED", viewModel.state.value.error)

        viewModel.create(ShortUrlDraft(longUrl = "https://destination.example/retry"))
        advanceUntilIdle()

        assertEquals(2, repository.createCalls)
        assertEquals(false, viewModel.state.value.saving)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun deleteFailureKeepsDeleteSpecificErrorAndReleasesWriteLock() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()
        repository.failNextMutation = true

        viewModel.delete(shortUrl("current"))
        advanceUntilIdle()

        assertEquals("DELETE_FAILED", viewModel.state.value.error)
        assertEquals(false, viewModel.state.value.saving)

        viewModel.delete(shortUrl("current"))
        advanceUntilIdle()

        assertEquals(2, repository.deleteCalls)
        assertEquals(false, viewModel.state.value.saving)
    }

    @Test
    fun inFlightMutationRemainsBoundToOriginalProfileAfterProfileSwitch() = runTest(dispatcher) {
        viewModel.load()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        repository.mutationGate = gate

        viewModel.create(ShortUrlDraft(longUrl = "https://destination.example/new"))
        runCurrent()
        assertEquals(listOf("profile-a"), repository.mutationProfileIds)

        profiles.activeId = "profile-b"
        viewModel.load()
        advanceUntilIdle()
        assertEquals("profile-b", viewModel.state.value.profileId)

        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("profile-a"), repository.mutationProfileIds)
        assertEquals("profile-b", viewModel.state.value.profileId)
        assertEquals(false, viewModel.state.value.saving)
    }

    // ---- Phase 2 feedback tests ----
    // The feedback flow is collected with backgroundScope so no event is
    // missed between the mutation and the assertion. The existing fakes are
    // reused unchanged; the only new behaviour under test is the emit.
    //
    // SharedFlow scheduling note: feedbackEvents is replay = 0, so an emit
    // with no subscriber yet is dropped — subscribe (runCurrent) before
    // emitting. And a single buffered emit is not delivered to the collector
    // by advanceUntilIdle() alone under StandardTestDispatcher; a following
    // runCurrent() flushes it. (In the app this is a non-issue: on a real
    // dispatcher the emit reaches the shell's collector immediately.)

    @Test
    fun createEmitsShortUrlCreatedFeedback() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()

        viewModel.create(ShortUrlDraft(longUrl = "https://destination.example/new"))
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf(AppFeedback.Message("feedback.shortUrlCreated")), received)
    }

    @Test
    fun updateEmitsShortUrlUpdatedFeedback() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()

        viewModel.update("current", null, ShortUrlUpdate(title = "Updated"))
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf(AppFeedback.Message("feedback.shortUrlUpdated")), received)
    }

    @Test
    fun deleteEmitsShortUrlDeletedFeedback() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()

        viewModel.delete(shortUrl("current"))
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf(AppFeedback.Message("feedback.shortUrlDeleted")), received)
    }

    @Test
    fun failedCreateEmitsSaveFailedErrorFeedbackAndKeepsErrorState() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()
        repository.failNextMutation = true

        viewModel.create(ShortUrlDraft(longUrl = "https://destination.example/new"))
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf(AppFeedback.Message("feedback.saveFailed", isError = true)), received)
        // The existing error String state is untouched by this phase.
        assertEquals("SAVE_FAILED", viewModel.state.value.error)
    }

    @Test
    fun failedDeleteEmitsDeleteFailedErrorFeedbackAndKeepsErrorState() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()
        repository.failNextMutation = true

        viewModel.delete(shortUrl("current"))
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf(AppFeedback.Message("feedback.deleteFailed", isError = true)), received)
        assertEquals("DELETE_FAILED", viewModel.state.value.error)
    }

    @Test
    fun emitFeedbackExposesTheChannelDirectly() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        runCurrent() // subscribe first: with replay = 0 an emit with no subscriber is dropped

        viewModel.emitFeedback(AppFeedback.Message("feedback.languageChanged"))
        advanceUntilIdle()
        runCurrent() // deliver the buffered emit to the collector

        assertEquals(listOf(AppFeedback.Message("feedback.languageChanged")), received)
    }

    // ---- Share intent (ACTION_SEND) tests ----
    // The fake list returns the created item on reload (allItems), matching
    // the server, which lists newest first — so the detail screen can
    // resolve the shared item after the post-create reload.

    @Test
    fun sharedUrlIsCreatedWithDefaultDomainAndMarkedForDetail() = runTest(dispatcher) {
        repository.allItems = listOf(shortUrl("created"), shortUrl("current"))
        viewModel.load()
        advanceUntilIdle()

        viewModel.handleSharedLongUrl("https://destination.example/shared")
        advanceUntilIdle()

        assertEquals(1, repository.createCalls)
        assertEquals("https://destination.example/shared", repository.lastDraft?.longUrl)
        assertEquals(null, repository.lastDraft?.domain)
        assertEquals("created", viewModel.state.value.shareCreated?.shortCode)
        assertEquals(true, viewModel.state.value.items.any { it.shortCode == "created" })
        assertEquals(false, viewModel.state.value.saving)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun sharedTextWithoutUrlEmitsNoUrlFeedback() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        runCurrent()

        viewModel.handleSharedText("just some words, no link here")
        advanceUntilIdle()
        runCurrent()

        assertEquals(0, repository.createCalls)
        assertEquals(
            listOf(AppFeedback.Message("feedback.noUrlInSharedText", isError = true)),
            received,
        )
    }

    @Test
    fun sharedTextWithUrlShortensTheFirstUrl() = runTest(dispatcher) {
        repository.allItems = listOf(shortUrl("created"), shortUrl("current"))
        viewModel.load()
        advanceUntilIdle()

        viewModel.handleSharedText("Check this: https://destination.example/shared!")
        advanceUntilIdle()

        assertEquals(1, repository.createCalls)
        assertEquals("https://destination.example/shared", repository.lastDraft?.longUrl)
        assertEquals("created", viewModel.state.value.shareCreated?.shortCode)
    }

    @Test
    fun sharedUrlWithoutActiveProfileDoesNothing() = runTest(dispatcher) {
        profiles.activeId = null

        viewModel.handleSharedLongUrl("https://destination.example/shared")
        advanceUntilIdle()

        assertEquals(0, repository.createCalls)
        assertEquals(null, viewModel.state.value.shareCreated)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun failedSharedCreateEmitsSaveFailedAndKeepsErrorState() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()
        repository.failNextMutation = true

        viewModel.handleSharedLongUrl("https://destination.example/shared")
        advanceUntilIdle()
        runCurrent()

        assertEquals(listOf(AppFeedback.Message("feedback.saveFailed", isError = true)), received)
        assertEquals("SAVE_FAILED", viewModel.state.value.error)
        assertEquals(null, viewModel.state.value.shareCreated)
        assertEquals(false, viewModel.state.value.saving)
    }

    @Test
    fun sharedUrlWhileWriteIsInFlightIsReportedAndNotAppliedTwice() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()
        val gate = CompletableDeferred<Unit>()
        repository.mutationGate = gate

        viewModel.create(ShortUrlDraft(longUrl = "https://destination.example/new"))
        runCurrent()
        assertEquals(1, repository.createCalls)

        viewModel.handleSharedLongUrl("https://destination.example/shared")
        runCurrent()

        gate.complete(Unit)
        advanceUntilIdle()
        runCurrent()

        assertEquals(1, repository.createCalls)
        assertEquals(
            listOf(
                AppFeedback.Message("feedback.saveFailed", isError = true),
                AppFeedback.Message("feedback.shortUrlCreated"),
            ),
            received,
        )
    }

    @Test
    fun consumeShareCreatedClearsTheDetailFlag() = runTest(dispatcher) {
        repository.allItems = listOf(shortUrl("created"), shortUrl("current"))
        viewModel.load()
        advanceUntilIdle()

        viewModel.handleSharedLongUrl("https://destination.example/shared")
        advanceUntilIdle()
        assertEquals("created", viewModel.state.value.shareCreated?.shortCode)

        viewModel.consumeShareCreated()
        assertEquals(null, viewModel.state.value.shareCreated)
    }

    @Test
    fun newerMetadataRequestWinsWhenOlderRequestCompletesLate() = runTest(dispatcher) {
        val staleDomains = CompletableDeferred<List<ShlinkDomain>>()
        repository.nextDomains = staleDomains
        viewModel.loadMetadata()
        runCurrent()

        profiles.activeId = "profile-b"
        repository.domains = listOf(ShlinkDomain("b.example", isDefault = true))
        viewModel.loadMetadata()
        advanceUntilIdle()
        staleDomains.complete(listOf(ShlinkDomain("a.example", isDefault = true)))
        advanceUntilIdle()

        assertEquals("profile-b", viewModel.state.value.profileId)
        assertEquals(listOf("b.example"), viewModel.state.value.availableDomains.map { it.domain })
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

        assertEquals("DEFAULT", repository.lastQuery?.domain)
        assertEquals(listOf("default"), viewModel.state.value.items.map { it.shortCode })
        assertEquals(1, viewModel.state.value.totalItems)
    }

    @Test
    fun olderProfileRequestCompletingAfterNewerRequestCannotReplaceActiveState() = runTest(dispatcher) {
        val staleProfileResponse = CompletableDeferred<ShortUrlPage>()
        repository.pendingPagesByProfile["profile-a"] = staleProfileResponse

        viewModel.load()
        runCurrent()

        profiles.activeId = "profile-b"
        viewModel.load()
        advanceUntilIdle()

        assertEquals("profile-b", viewModel.state.value.profileId)
        assertEquals("current", viewModel.state.value.items.single().shortCode)
        assertEquals(false, viewModel.state.value.loading)

        staleProfileResponse.complete(page("stale-profile-a"))
        advanceUntilIdle()

        assertEquals("profile-b", viewModel.state.value.profileId)
        assertEquals("current", viewModel.state.value.items.single().shortCode)
        assertEquals(false, viewModel.state.value.loading)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun staleFailureAfterProfileSwitchCannotOverwriteNewerProfileState() = runTest(dispatcher) {
        val staleProfileResponse = CompletableDeferred<ShortUrlPage>()
        repository.pendingPagesByProfile["profile-a"] = staleProfileResponse

        viewModel.load()
        runCurrent()

        profiles.activeId = "profile-b"
        viewModel.load()
        advanceUntilIdle()

        assertEquals("profile-b", viewModel.state.value.profileId)
        assertEquals(null, viewModel.state.value.error)

        staleProfileResponse.completeExceptionally(IllegalStateException("stale profile failure"))
        advanceUntilIdle()

        assertEquals("profile-b", viewModel.state.value.profileId)
        assertEquals("current", viewModel.state.value.items.single().shortCode)
        assertEquals(false, viewModel.state.value.loading)
        assertEquals(null, viewModel.state.value.error)
    }

    @Test
    fun loadVisitsLoadsHistoryForSelectedLink() = runTest(dispatcher) {
        val newest = recentVisit(hoursAgo = 1)
        val older = recentVisit(hoursAgo = 25)
        repository.visitsByCode = mapOf("abc" to listOf(newest, older))
        viewModel.load()
        advanceUntilIdle()

        viewModel.loadVisits("abc", null)
        advanceUntilIdle()

        val visits = viewModel.state.value.visits
        assertTrue(visits is ShortUrlVisitsUiState.Loaded)
        val stats = (visits as ShortUrlVisitsUiState.Loaded).stats
        assertEquals(newest.date, stats.lastVisitDate)
        assertEquals(2L, stats.visitsInWindow)
        assertEquals("abc", viewModel.state.value.visitsShortCode)
        assertEquals(1, repository.visitsCalls)
    }

    @Test
    fun loadVisitsCachesStatsForSameLink() = runTest(dispatcher) {
        repository.visitsByCode = mapOf("abc" to listOf(recentVisit(hoursAgo = 1)))
        viewModel.load()
        advanceUntilIdle()

        viewModel.loadVisits("abc", null)
        advanceUntilIdle()
        viewModel.loadVisits("abc", null)
        advanceUntilIdle()

        assertEquals(1, repository.visitsCalls)
    }

    @Test
    fun loadVisitsFailureEmitsFeedbackAndKeepsListState() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()
        repository.nextVisitsFailure = IllegalStateException("Simulated visits failure")

        viewModel.loadVisits("abc", null)
        advanceUntilIdle()
        runCurrent()

        assertEquals(ShortUrlVisitsUiState.Failed, viewModel.state.value.visits)
        assertEquals(listOf(AppFeedback.Message("feedback.visitsLoadFailed", isError = true)), received)
        assertEquals(null, viewModel.state.value.error)
        assertEquals(1, viewModel.state.value.items.size)
    }

    @Test
    fun retryVisitsReloadsAfterFailure() = runTest(dispatcher) {
        repository.nextVisitsFailure = IllegalStateException("Simulated visits failure")
        viewModel.load()
        advanceUntilIdle()
        viewModel.loadVisits("abc", null)
        advanceUntilIdle()
        assertEquals(ShortUrlVisitsUiState.Failed, viewModel.state.value.visits)

        repository.visitsByCode = mapOf("abc" to listOf(recentVisit(hoursAgo = 1)))
        viewModel.retryVisits()
        advanceUntilIdle()

        assertTrue(viewModel.state.value.visits is ShortUrlVisitsUiState.Loaded)
        assertEquals(2, repository.visitsCalls)
    }

    @Test
    fun loadWeeklyTopLinksLoadsOncePerProfile() = runTest(dispatcher) {
        repository.weeklyResult = WeeklyTopLinksResult(
            links = listOf(WeeklyTopLink("abc", "https://s.example/abc", null, null, 4)),
            visitsExamined = 4,
            capped = false,
        )
        viewModel.load()
        advanceUntilIdle()

        viewModel.loadWeeklyTopLinks()
        advanceUntilIdle()
        viewModel.loadWeeklyTopLinks()
        advanceUntilIdle()

        assertEquals(1, repository.weeklyCalls)
        assertEquals(listOf("abc"), viewModel.state.value.weeklyTopLinks.result?.links?.map { it.shortCode })

        profiles.activeId = "profile-b"
        viewModel.loadWeeklyTopLinks()
        advanceUntilIdle()
        assertEquals(2, repository.weeklyCalls)
    }

    @Test
    fun loadWeeklyTopLinksFailureEmitsFeedback() = runTest(dispatcher) {
        val received = mutableListOf<AppFeedback>()
        backgroundScope.launch { viewModel.feedbackEvents.toList(received) }
        viewModel.load()
        advanceUntilIdle()
        repository.nextWeeklyFailure = IllegalStateException("Simulated top links failure")

        viewModel.loadWeeklyTopLinks()
        advanceUntilIdle()
        runCurrent()

        assertEquals(true, viewModel.state.value.weeklyTopLinks.failed)
        assertEquals(listOf(AppFeedback.Message("feedback.topLinksLoadFailed", isError = true)), received)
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
        var listCalls = 0
        var nextListFailure: Exception? = null
        var lastQuery: ShortUrlQuery? = null
        var nextPage: CompletableDeferred<ShortUrlPage>? = null
        val pendingPagesByProfile = mutableMapOf<String, CompletableDeferred<ShortUrlPage>>()
        var nextDomains: CompletableDeferred<List<ShlinkDomain>>? = null
        var domains: List<ShlinkDomain> = emptyList()
        var allItems: List<ShortUrl> = emptyList()
        var mutationGate: CompletableDeferred<Unit>? = null
        var failNextMutation = false
        var mutationCancelled = false
        var createCalls = 0
        var lastDraft: ShortUrlDraft? = null
        var updateCalls = 0
        var deleteCalls = 0
        val mutationProfileIds = mutableListOf<String>()
        var visitsCalls = 0
        var visitsByCode: Map<String, List<ShortUrlVisit>> = emptyMap()
        var nextVisitsFailure: Exception? = null
        var weeklyCalls = 0
        var weeklyResult: WeeklyTopLinksResult = WeeklyTopLinksResult(emptyList(), 0, false)
        var nextWeeklyFailure: Exception? = null

        private suspend fun awaitMutation(profileId: String) {
            mutationProfileIds += profileId
            val gate = mutationGate
            mutationGate = null
            try {
                gate?.await()
            } catch (exception: kotlinx.coroutines.CancellationException) {
                mutationCancelled = true
                throw exception
            }
            if (failNextMutation) {
                failNextMutation = false
                throw IllegalStateException("Simulated write failure")
            }
        }

        override suspend fun list(profileId: String, query: ShortUrlQuery): ShortUrlPage {
            listCalls++
            nextListFailure?.let { failure ->
                nextListFailure = null
                throw failure
            }
            lastProfileId = profileId
            lastQuery = query
            val profilePending = pendingPagesByProfile.remove(profileId)
            if (profilePending != null) {
                return awaitIgnoringCancellation(profilePending)
            }
            val pending = nextPage
            nextPage = null
            if (pending != null) return pending.await()
            if (allItems.isNotEmpty()) {
                val filteredItems = if (query.domain == "DEFAULT") {
                    allItems.filter { it.domain == null }
                } else {
                    allItems
                }
                val items = filteredItems.drop((query.page - 1) * query.itemsPerPage).take(query.itemsPerPage)
                val pages = (filteredItems.size + query.itemsPerPage - 1) / query.itemsPerPage
                return ShortUrlPage(
                    items = items,
                    pagination = ShortUrlPagination(query.page, pages, query.itemsPerPage, items.size, filteredItems.size),
                )
            }
            return page("current")
        }
        override suspend fun get(profileId: String, shortCode: String, domain: String?) = shortUrl(shortCode)
        override suspend fun create(profileId: String, draft: ShortUrlDraft): ShortUrl {
            createCalls++
            lastDraft = draft
            awaitMutation(profileId)
            return shortUrl("created")
        }
        override suspend fun update(profileId: String, shortCode: String, update: ShortUrlUpdate, domain: String?): ShortUrl {
            updateCalls++
            awaitMutation(profileId)
            return shortUrl(shortCode)
        }
        override suspend fun delete(profileId: String, shortCode: String, domain: String?) {
            deleteCalls++
            awaitMutation(profileId)
        }
        override suspend fun getDomains(profileId: String): List<ShlinkDomain> {
            val pending = nextDomains
            nextDomains = null
            return pending?.await() ?: domains
        }
        override suspend fun getTags(profileId: String) = emptyList<String>()
        override suspend fun getRecentVisits(profileId: String, shortCode: String, domain: String?): List<ShortUrlVisit> {
            visitsCalls++
            nextVisitsFailure?.let { failure ->
                nextVisitsFailure = null
                throw failure
            }
            return visitsByCode[shortCode].orEmpty()
        }
        override suspend fun getWeeklyTopLinks(profileId: String): WeeklyTopLinksResult {
            weeklyCalls++
            nextWeeklyFailure?.let { failure ->
                nextWeeklyFailure = null
                throw failure
            }
            return weeklyResult
        }
    }

    companion object {
        private fun recentVisit(hoursAgo: Long): ShortUrlVisit {
            val date = DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(
                OffsetDateTime.now(ZoneOffset.UTC).minusHours(hoursAgo),
            )
            return ShortUrlVisit(date, null, null)
        }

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
