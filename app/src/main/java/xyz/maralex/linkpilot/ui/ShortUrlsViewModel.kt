package xyz.maralex.linkpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import xyz.maralex.linkpilot.domain.connection.GetConnectionProfilesUseCase
import xyz.maralex.linkpilot.domain.shorturl.*

data class ShortUrlsUiState(
    val profileId: String? = null,
    val profileName: String? = null,
    val items: List<ShortUrl> = emptyList(),
    val selected: ShortUrl? = null,
    val page: Int = 1,
    val pagesCount: Int = 0,
    val totalItems: Int = 0,
    val itemsPerPage: Int = 20,
    val searchTerm: String = "",
    val domain: String? = null,
    val tags: List<String> = emptyList(),
    /** Server-side list sort order, sent as ShortUrlQuery.orderBy. */
    val sortOrder: ShortUrlSort = ShortUrlSort.NEWEST,
    val availableDomains: List<ShlinkDomain> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
    /**
     * Short URL created from a share intent (ACTION_SEND). The shell
     * navigates to its detail screen and clears the field via
     * [ShortUrlsViewModel.consumeShareCreated]. Null in every other flow.
     */
    val shareCreated: ShortUrl? = null,
    /** Detail-screen visit history: which link it belongs to, and its loading state. */
    val visitsShortCode: String? = null,
    val visitsDomain: String? = null,
    val visitsProfileId: String? = null,
    val visits: ShortUrlVisitsUiState = ShortUrlVisitsUiState.Idle,
    /** Dashboard weekly top links, loaded once per profile. */
    val weeklyTopLinks: WeeklyTopLinksUiState = WeeklyTopLinksUiState(),
) {
    /**
     * True when the user narrowed the list with a search term or a
     * domain/tag filter. The list screen uses it for the "no results"
     * empty state instead of the "no links yet" one.
     */
    val hasActiveSearchOrFilter: Boolean
        get() = searchTerm.isNotBlank() || domain != null || tags.isNotEmpty()
}

/** Loading state of the per-link visit history on the detail screen. */
sealed interface ShortUrlVisitsUiState {
    data object Idle : ShortUrlVisitsUiState
    data object Loading : ShortUrlVisitsUiState
    data class Loaded(val stats: ShortUrlVisitStats) : ShortUrlVisitsUiState
    data object Failed : ShortUrlVisitsUiState
}

data class WeeklyTopLinksUiState(
    val profileId: String? = null,
    val loading: Boolean = false,
    val result: WeeklyTopLinksResult? = null,
    val failed: Boolean = false,
)

class ShortUrlsViewModel(
    private val getProfiles: GetConnectionProfilesUseCase,
    private val listShortUrls: ListShortUrlsUseCase,
    private val getShortUrl: GetShortUrlUseCase,
    private val createShortUrl: CreateShortUrlUseCase,
    private val updateShortUrl: UpdateShortUrlUseCase,
    private val deleteShortUrl: DeleteShortUrlUseCase,
    private val metadata: GetShortUrlMetadataUseCase,
    private val getVisitStats: GetShortUrlVisitStatsUseCase,
    private val getWeeklyTopLinks: GetWeeklyTopLinksUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ShortUrlsUiState())
    val state: StateFlow<ShortUrlsUiState> = mutableState.asStateFlow()
    // Phase 2 feedback channel (see AppFeedback.kt). No replay: a message is
    // shown only while the shell is collecting; one extra buffer slot absorbs
    // the emit/show race so a single event is never lost to a slow collector.
    private val mutableFeedbackEvents = MutableSharedFlow<AppFeedback>(replay = 0, extraBufferCapacity = 1)
    val feedbackEvents: SharedFlow<AppFeedback> = mutableFeedbackEvents.asSharedFlow()
    private var loadJob: Job? = null
    private var detailJob: Job? = null
    private var metadataJob: Job? = null
    private var searchJob: Job? = null
    private var visitsJob: Job? = null
    private var weeklyTopLinksJob: Job? = null
    private val metadataRequests = RequestGeneration()
    private val loadRequests = RequestGeneration()
    private val mutationGate = ViewModelOperationGate()
    private var configuredItemsPerPage = 20

    fun load(page: Int = 1) {
        if (page < 1) return
        loadJob?.cancel()
        val generation = loadRequests.next()
        loadJob = viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null, itemsPerPage = configuredItemsPerPage)
            try {
                val snapshot = getProfiles()
                val profileId = snapshot.activeProfileId
                val profile = snapshot.profiles.firstOrNull { it.id == profileId }
                if (profileId == null || profile == null) {
                    if (loadRequests.isCurrent(generation)) {
                        mutableState.value = ShortUrlsUiState(loading = false, error = "NO_ACTIVE_PROFILE")
                    }
                    return@launch
                }

                val previous = mutableState.value
                val profileChanged = previous.profileId != profileId
                if (profileChanged) {
                    // Reset profile-scoped data, but keep user-entered filters. In particular,
                    // the first load after a debounced search must not discard its search term.
                    mutableState.value = ShortUrlsUiState(
                        profileId = profileId,
                        profileName = profile.name,
                        searchTerm = previous.searchTerm,
                        domain = previous.domain,
                        tags = previous.tags,
                        sortOrder = previous.sortOrder,
                        itemsPerPage = configuredItemsPerPage,
                        loading = true,
                    )
                }
                val current = mutableState.value
                val query = ShortUrlQuery(
                    page = page,
                    itemsPerPage = configuredItemsPerPage,
                    searchTerm = current.searchTerm,
                    tags = current.tags,
                    domain = current.domain,
                    orderBy = current.sortOrder.orderBy,
                )
                val defaultDomain = current.availableDomains.firstOrNull { it.isDefault }?.domain
                val result = if (current.domain != null && current.domain == defaultDomain) {
                    // Shlink v3 defines the literal DEFAULT domain filter. Keep server-side
                    // pagination so each UI page costs one bounded API request.
                    listShortUrls(profileId, query.copy(domain = "DEFAULT"))
                } else {
                    listShortUrls(profileId, query)
                }
                val domains = metadata.domains(profileId)
                val tags = metadata.tags(profileId)
                if (!loadRequests.isCurrent(generation)) return@launch
                if (getProfiles().activeProfileId != profileId) {
                    load(1)
                    return@launch
                }
                mutableState.value = mutableState.value.copy(
                    profileId = profileId,
                    profileName = profile.name,
                    items = result.items,
                    page = result.pagination.currentPage,
                    pagesCount = result.pagination.pagesCount,
                    totalItems = result.pagination.totalItems,
                    availableDomains = domains,
                    availableTags = tags,
                    loading = false,
                    error = null,
                    selected = null,
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (loadRequests.isCurrent(generation)) {
                    mutableState.value = mutableState.value.copy(loading = false, error = exception.toUiError("LOAD_FAILED"))
                }
            }
        }
    }

    fun loadMetadata() {
        metadataJob?.cancel()
        val generation = metadataRequests.next()
        metadataJob = viewModelScope.launch {
            var requestedProfileId: String? = null
            try {
                val snapshot = getProfiles()
                val profileId = snapshot.activeProfileId
                requestedProfileId = profileId
                val profile = snapshot.profiles.firstOrNull { it.id == profileId }
                if (profileId == null || profile == null) {
                    if (metadataRequests.isCurrent(generation)) {
                        mutableState.value = mutableState.value.copy(error = "NO_ACTIVE_PROFILE")
                    }
                    return@launch
                }
                val domains = metadata.domains(profileId)
                val tags = metadata.tags(profileId)
                if (!metadataRequests.isCurrent(generation)) return@launch
                if (getProfiles().activeProfileId != profileId) return@launch
                val currentProfileId = mutableState.value.profileId
                if (currentProfileId != null && currentProfileId != profileId) return@launch
                mutableState.value = mutableState.value.copy(
                    profileId = profileId,
                    profileName = profile.name,
                    availableDomains = domains,
                    availableTags = tags,
                    error = null,
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                if (metadataRequests.isCurrent(generation) &&
                    (requestedProfileId == null || mutableState.value.profileId == null ||
                        mutableState.value.profileId == requestedProfileId)
                ) {
                    mutableState.value = mutableState.value.copy(error = "METADATA_FAILED")
                }
            }
        }
    }

    fun setItemsPerPage(value: Int) {
        val normalized = value.takeIf { it in listOf(10, 20, 50, 100) } ?: 20
        if (configuredItemsPerPage == normalized) return
        configuredItemsPerPage = normalized
        mutableState.value = mutableState.value.copy(itemsPerPage = normalized, page = 1)
        load(1)
    }

    fun search(value: String) {
        mutableState.value = mutableState.value.copy(searchTerm = value)
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            load(1)
        }
    }

    fun filterDomain(value: String?) {
        searchJob?.cancel()
        mutableState.value = mutableState.value.copy(domain = value)
        load(1)
    }

    fun filterTags(value: List<String>) {
        searchJob?.cancel()
        mutableState.value = mutableState.value.copy(tags = value.distinct())
        load(1)
    }

    /**
     * Changes the list sort order (server-side via ShortUrlQuery.orderBy)
     * and reloads from page 1. Re-selecting the current order is a no-op,
     * so tapping it again never costs another request.
     */
    fun setSortOrder(sort: ShortUrlSort) {
        if (mutableState.value.sortOrder == sort) return
        mutableState.value = mutableState.value.copy(sortOrder = sort)
        load(1)
    }

    fun open(shortUrl: ShortUrl) {
        detailJob?.cancel()
        detailJob = viewModelScope.launch {
            val profileId = mutableState.value.profileId ?: return@launch
            try {
                val details = getShortUrl(profileId, shortUrl.shortCode, shortUrl.domain)
                if (getProfiles().activeProfileId == profileId && mutableState.value.profileId == profileId) {
                    mutableState.value = mutableState.value.copy(selected = details, error = null)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (mutableState.value.profileId == profileId) {
                    mutableState.value = mutableState.value.copy(error = exception.toUiError("DETAIL_FAILED"))
                }
            }
        }
    }

    fun closeDetails() {
        detailJob?.cancel()
        mutableState.value = mutableState.value.copy(selected = null)
    }

    /**
     * Loads the visit history for the detail screen: last visit plus
     * visits per day for the last 7 days. Results are cached per profile
     * and short code for the session; reopening the same link reuses
     * them, opening another link reloads. A failure leaves the list
     * state untouched: only the visits section reports it, through the
     * feedback channel, so a failed history never looks like zero visits.
     */
    fun loadVisits(shortCode: String, domain: String?, force: Boolean = false) {
        visitsJob?.cancel()
        visitsJob = viewModelScope.launch {
            try {
                // Prefer the live active profile: the list state can still
                // name the previous profile right after a switch.
                val profileId = getProfiles().activeProfileId ?: mutableState.value.profileId
                if (profileId == null) return@launch
                val current = mutableState.value
                if (!force && current.visitsProfileId == profileId &&
                    current.visitsShortCode == shortCode &&
                    current.visits is ShortUrlVisitsUiState.Loaded
                ) return@launch
                mutableState.value = current.copy(
                    visitsProfileId = profileId,
                    visitsShortCode = shortCode,
                    visitsDomain = domain,
                    visits = ShortUrlVisitsUiState.Loading,
                )
                val stats = getVisitStats(profileId, shortCode, domain)
                if (getProfiles().activeProfileId == profileId &&
                    mutableState.value.visitsShortCode == shortCode
                ) {
                    mutableState.value = mutableState.value.copy(
                        visits = ShortUrlVisitsUiState.Loaded(stats),
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                if (mutableState.value.visitsShortCode == shortCode) {
                    mutableState.value = mutableState.value.copy(visits = ShortUrlVisitsUiState.Failed)
                    emitFeedback(AppFeedback.Message("feedback.visitsLoadFailed", isError = true))
                }
            }
        }
    }

    /** Re-reads the visit history for the currently open detail link. */
    fun retryVisits() {
        val state = mutableState.value
        val shortCode = state.visitsShortCode ?: return
        loadVisits(shortCode, state.visitsDomain, force = true)
    }

    /**
     * Loads the dashboard's weekly top links once per profile; entering
     * the dashboard again reuses the result. A failure is reported
     * through the feedback channel and keeps any previous result.
     */
    fun loadWeeklyTopLinks(force: Boolean = false) {
        weeklyTopLinksJob?.cancel()
        weeklyTopLinksJob = viewModelScope.launch {
            try {
                // Prefer the live active profile: the list state can still
                // name the previous profile right after a switch.
                val profileId = getProfiles().activeProfileId ?: mutableState.value.profileId
                if (profileId == null) return@launch
                val current = mutableState.value.weeklyTopLinks
                if (!force && current.profileId == profileId && current.result != null) return@launch
                mutableState.value = mutableState.value.copy(
                    weeklyTopLinks = WeeklyTopLinksUiState(profileId = profileId, loading = true),
                )
                val result = getWeeklyTopLinks(profileId)
                if (getProfiles().activeProfileId == profileId) {
                    mutableState.value = mutableState.value.copy(
                        weeklyTopLinks = WeeklyTopLinksUiState(profileId = profileId, result = result),
                    )
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(
                    weeklyTopLinks = mutableState.value.weeklyTopLinks.copy(loading = false, failed = true),
                )
                emitFeedback(AppFeedback.Message("feedback.topLinksLoadFailed", isError = true))
            }
        }
    }

    // Phase 2: every mutation reports its outcome as a locale-keyed feedback
    // event. The error itself still lands in state.error exactly as before.
    fun create(draft: ShortUrlDraft) = mutate(
        onSuccessFeedback = AppFeedback.Message("feedback.shortUrlCreated"),
        onFailureFeedback = AppFeedback.Message("feedback.saveFailed", isError = true),
    ) { profileId ->
        createShortUrl(profileId, draft)
    }

    fun update(shortCode: String, domain: String?, update: ShortUrlUpdate) = mutate(
        onSuccessFeedback = AppFeedback.Message("feedback.shortUrlUpdated"),
        onFailureFeedback = AppFeedback.Message("feedback.saveFailed", isError = true),
    ) { profileId ->
        updateShortUrl(profileId, shortCode, update, domain)
    }

    fun delete(shortUrl: ShortUrl) = runMutation(
        fallback = "DELETE_FAILED",
        onSuccessFeedback = AppFeedback.Message("feedback.shortUrlDeleted"),
        onFailureFeedback = AppFeedback.Message("feedback.deleteFailed", isError = true),
    ) { profileId ->
        deleteShortUrl(profileId, shortUrl.shortCode, shortUrl.domain)
    }

    /**
     * Share-intent entry point (ACTION_SEND, text/plain), called from
     * MainActivity. Extracts the first URL from the shared text and shortens
     * it; text without a URL reports an error through the feedback channel.
     * Never throws and never silently does nothing.
     */
    fun handleSharedText(text: String?) {
        val url = SharedUrlExtractor.extractFirstUrl(text)
        if (url == null) {
            viewModelScope.launch {
                emitFeedback(AppFeedback.Message("feedback.noUrlInSharedText", isError = true))
            }
            return
        }
        handleSharedLongUrl(url)
    }

    /**
     * Shortens [longUrl] with the default domain (draft domain stays null)
     * and marks the result in [ShortUrlsUiState.shareCreated] so the shell
     * opens its detail screen. With no active profile yet the app simply
     * opens normally (setup wizard) instead of failing: the call returns
     * without feedback because the shell is not mounted in that case.
     * Uses the same write gate as the other mutations so a share arriving
     * while a write is in flight is reported instead of applied twice.
     */
    fun handleSharedLongUrl(longUrl: String) {
        viewModelScope.launch {
            try {
                val snapshot = getProfiles()
                val profileId = snapshot.activeProfileId
                val profile = snapshot.profiles.firstOrNull { it.id == profileId }
                if (profileId == null || profile == null) return@launch
                if (!mutationGate.tryAcquire()) {
                    emitFeedback(AppFeedback.Message("feedback.saveFailed", isError = true))
                    return@launch
                }
                try {
                    mutableState.value = mutableState.value.copy(saving = true, error = null)
                    val created = createShortUrl(profileId, ShortUrlDraft(longUrl = longUrl))
                    // Prepend the created item so the detail screen can
                    // resolve it immediately; the reload below refreshes the
                    // canonical page (newest first, so it stays on page 1).
                    mutableState.value = mutableState.value.copy(
                        profileId = profileId,
                        profileName = profile.name,
                        items = listOf(created) + mutableState.value.items.filterNot {
                            it.shortCode == created.shortCode && it.domain == created.domain
                        },
                        saving = false,
                        error = null,
                        shareCreated = created,
                    )
                    emitFeedback(AppFeedback.Message("feedback.shortUrlCreated"))
                    load(1)
                } finally {
                    mutationGate.release()
                    mutableState.value = mutableState.value.copy(saving = false)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    error = exception.toUiError("SAVE_FAILED"),
                )
                emitFeedback(AppFeedback.Message("feedback.saveFailed", isError = true))
            }
        }
    }

    /** Clears [ShortUrlsUiState.shareCreated] after the shell navigated to it. */
    fun consumeShareCreated() {
        mutableState.value = mutableState.value.copy(shareCreated = null)
    }

    /**
     * Emits one feedback event for the shell snackbar. Public so callers
     * outside a mutation (e.g. future copy/share actions) can reuse the
     * channel; the shell is the only collector.
     */
    suspend fun emitFeedback(feedback: AppFeedback) {
        mutableFeedbackEvents.emit(feedback)
    }

    private fun mutate(
        onSuccessFeedback: AppFeedback? = null,
        onFailureFeedback: AppFeedback? = null,
        action: suspend (String) -> ShortUrl,
    ) = runMutation(
        onSuccessFeedback = onSuccessFeedback,
        onFailureFeedback = onFailureFeedback,
    ) { profileId ->
        action(profileId)
        Unit
    }

    /**
     * Serializes remote writes. A second UI event is ignored while a write is in flight:
     * cancelling a coroutine cannot guarantee that a non-idempotent HTTP request was not
     * already received and applied by Shlink.
     */
    private fun runMutation(
        fallback: String = "SAVE_FAILED",
        onSuccessFeedback: AppFeedback? = null,
        onFailureFeedback: AppFeedback? = null,
        action: suspend (String) -> Unit,
    ) {
        val profileId = synchronized(this) {
            if (!mutationGate.tryAcquire()) return
            val selectedProfileId = mutableState.value.profileId
            if (selectedProfileId == null) {
                mutationGate.release()
                return
            }
            mutableState.value = mutableState.value.copy(saving = true, error = null)
            selectedProfileId
        }

        viewModelScope.launch {
            var reloadAfterMutation = false
            var outcome: AppFeedback? = null
            try {
                val beforeWrite = getProfiles()
                if (beforeWrite.activeProfileId != profileId ||
                    beforeWrite.profiles.none { it.id == profileId }
                ) {
                    mutableState.value = mutableState.value.copy(error = "PROFILE_CHANGED")
                    reloadAfterMutation = true
                } else {
                    action(profileId)
                    outcome = onSuccessFeedback
                    if (getProfiles().activeProfileId == profileId) {
                        mutableState.value = mutableState.value.copy(selected = null)
                    }
                    // Reload against the currently active profile, not a stale captured profile.
                    reloadAfterMutation = true
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (exception: Exception) {
                if (mutableState.value.profileId == profileId) {
                    mutableState.value = mutableState.value.copy(
                        error = exception.toUiError(fallback),
                    )
                    outcome = onFailureFeedback
                }
            } finally {
                synchronized(this@ShortUrlsViewModel) {
                    mutationGate.release()
                    mutableState.value = mutableState.value.copy(saving = false)
                }
            }

            // Feedback is emitted after the lock is released, before the reload,
            // so the snackbar is never blocked behind the list refresh.
            outcome?.let { emitFeedback(it) }

            if (reloadAfterMutation) {
                load(1)
            }
        }
    }

}

private fun Exception.toUiError(fallback: String): String = ShortUrlUiErrorMapper.map(this, fallback)
