package xyz.maralex.linkpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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
    val availableDomains: List<ShlinkDomain> = emptyList(),
    val availableTags: List<String> = emptyList(),
    val loading: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
)

class ShortUrlsViewModel(
    private val getProfiles: GetConnectionProfilesUseCase,
    private val listShortUrls: ListShortUrlsUseCase,
    private val getShortUrl: GetShortUrlUseCase,
    private val createShortUrl: CreateShortUrlUseCase,
    private val updateShortUrl: UpdateShortUrlUseCase,
    private val deleteShortUrl: DeleteShortUrlUseCase,
    private val metadata: GetShortUrlMetadataUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ShortUrlsUiState())
    val state: StateFlow<ShortUrlsUiState> = mutableState.asStateFlow()
    private var loadJob: Job? = null
    private var detailJob: Job? = null
    private var metadataJob: Job? = null
    private var searchJob: Job? = null
    private var metadataGeneration = 0L
    private var mutationInProgress = false
    private var requestGeneration = 0L
    private var configuredItemsPerPage = 20

    fun load(page: Int = 1) {
        if (page < 1) return
        loadJob?.cancel()
        val generation = ++requestGeneration
        loadJob = viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null, itemsPerPage = configuredItemsPerPage)
            try {
                val snapshot = getProfiles()
                val profileId = snapshot.activeProfileId
                val profile = snapshot.profiles.firstOrNull { it.id == profileId }
                if (profileId == null || profile == null) {
                    if (generation == requestGeneration) {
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
                if (generation != requestGeneration) return@launch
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
                if (generation == requestGeneration) {
                    mutableState.value = mutableState.value.copy(loading = false, error = exception.toUiError("LOAD_FAILED"))
                }
            }
        }
    }

    fun loadMetadata() {
        metadataJob?.cancel()
        val generation = ++metadataGeneration
        metadataJob = viewModelScope.launch {
            var requestedProfileId: String? = null
            try {
                val snapshot = getProfiles()
                val profileId = snapshot.activeProfileId
                requestedProfileId = profileId
                val profile = snapshot.profiles.firstOrNull { it.id == profileId }
                if (profileId == null || profile == null) {
                    if (generation == metadataGeneration) {
                        mutableState.value = mutableState.value.copy(error = "NO_ACTIVE_PROFILE")
                    }
                    return@launch
                }
                val domains = metadata.domains(profileId)
                val tags = metadata.tags(profileId)
                if (generation != metadataGeneration) return@launch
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
                if (generation == metadataGeneration &&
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

    fun create(draft: ShortUrlDraft) = mutate { profileId ->
        createShortUrl(profileId, draft)
    }

    fun update(shortCode: String, domain: String?, update: ShortUrlUpdate) = mutate { profileId ->
        updateShortUrl(profileId, shortCode, update, domain)
    }

    fun delete(shortUrl: ShortUrl) = runMutation("DELETE_FAILED") { profileId ->
        deleteShortUrl(profileId, shortUrl.shortCode, shortUrl.domain)
    }

    private fun mutate(action: suspend (String) -> ShortUrl) = runMutation { profileId ->
        action(profileId)
        Unit
    }

    /**
     * Serializes remote writes. A second UI event is ignored while a write is in flight:
     * cancelling a coroutine cannot guarantee that a non-idempotent HTTP request was not
     * already received and applied by Shlink.
     */
    private fun runMutation(fallback: String = "SAVE_FAILED", action: suspend (String) -> Unit) {
        val profileId = synchronized(this) {
            if (mutationInProgress) return
            val selectedProfileId = mutableState.value.profileId ?: return
            mutationInProgress = true
            mutableState.value = mutableState.value.copy(saving = true, error = null)
            selectedProfileId
        }

        viewModelScope.launch {
            var reloadAfterMutation = false
            try {
                val beforeWrite = getProfiles()
                if (beforeWrite.activeProfileId != profileId ||
                    beforeWrite.profiles.none { it.id == profileId }
                ) {
                    mutableState.value = mutableState.value.copy(error = "PROFILE_CHANGED")
                    reloadAfterMutation = true
                } else {
                    action(profileId)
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
                }
            } finally {
                synchronized(this@ShortUrlsViewModel) {
                    mutationInProgress = false
                    mutableState.value = mutableState.value.copy(saving = false)
                }
            }

            if (reloadAfterMutation) {
                load(1)
            }
        }
    }

}

private fun Exception.toUiError(fallback: String): String = when (this) {
    is ShortUrlException -> when (reason) {
        ShortUrlFailureReason.AUTHENTICATION -> "AUTH_FAILED"
        ShortUrlFailureReason.PERMISSION_DENIED -> "PERMISSION_DENIED"
        ShortUrlFailureReason.NOT_FOUND -> "RESOURCE_NOT_FOUND"
        ShortUrlFailureReason.CONFLICT -> "CONFLICT"
        ShortUrlFailureReason.REJECTED -> "OPERATION_REJECTED"
        ShortUrlFailureReason.RATE_LIMITED -> "RATE_LIMITED"
        ShortUrlFailureReason.SERVER -> "SERVER_ERROR"
        ShortUrlFailureReason.VALIDATION -> "VALIDATION_FAILED"
        ShortUrlFailureReason.UNKNOWN -> fallback
    }
    else -> fallback
}
