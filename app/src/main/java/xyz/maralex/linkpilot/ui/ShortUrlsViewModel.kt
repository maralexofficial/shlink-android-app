package xyz.maralex.linkpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import xyz.maralex.linkpilot.core.data.shorturl.ShlinkApiException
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
    private var mutationInProgress = false
    private var requestGeneration = 0L

    fun load(page: Int = 1) {
        if (page < 1) return
        loadJob?.cancel()
        val generation = ++requestGeneration
        loadJob = viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null)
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
                    mutableState.value = ShortUrlsUiState(
                        profileId = profileId,
                        profileName = profile.name,
                        loading = true,
                    )
                }
                val current = mutableState.value
                val query = ShortUrlQuery(
                    page = page,
                    itemsPerPage = 20,
                    searchTerm = current.searchTerm,
                    tags = current.tags,
                    domain = current.domain,
                )
                val defaultDomain = current.availableDomains.firstOrNull { it.isDefault }?.domain
                val result = if (current.domain != null && current.domain == defaultDomain) {
                    // Shlink treats its default domain as an unassigned domain on short URLs.
                    // Fetch all matching records without the domain parameter and filter locally.
                    val allDefaultDomainItems = mutableListOf<ShortUrl>()
                    var apiPage = 1
                    var apiPagesCount: Int
                    do {
                        val apiResult = listShortUrls(
                            profileId,
                            query.copy(page = apiPage, itemsPerPage = 100, domain = null),
                        )
                        allDefaultDomainItems += apiResult.items.filter {
                            it.domain == null || it.domain == defaultDomain
                        }
                        apiPagesCount = apiResult.pagination.pagesCount
                        apiPage++
                    } while (apiPage <= apiPagesCount)

                    val totalItems = allDefaultDomainItems.size
                    val pagesCount = (totalItems + query.itemsPerPage - 1) / query.itemsPerPage
                    val pageItems = allDefaultDomainItems
                        .drop((page - 1) * query.itemsPerPage)
                        .take(query.itemsPerPage)
                    ShortUrlPage(
                        items = pageItems,
                        pagination = ShortUrlPagination(
                            currentPage = page,
                            pagesCount = pagesCount,
                            itemsPerPage = query.itemsPerPage,
                            itemsInCurrentPage = pageItems.size,
                            totalItems = totalItems,
                        ),
                    )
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
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null)
            try {
                val snapshot = getProfiles()
                val profileId = snapshot.activeProfileId
                val profile = snapshot.profiles.firstOrNull { it.id == profileId }
                if (profileId == null || profile == null) {
                    mutableState.value = mutableState.value.copy(loading = false, error = "NO_ACTIVE_PROFILE")
                    return@launch
                }
                val domains = metadata.domains(profileId)
                val tags = metadata.tags(profileId)
                if (getProfiles().activeProfileId == profileId) {
                    mutableState.value = mutableState.value.copy(
                        profileId = profileId,
                        profileName = profile.name,
                        availableDomains = domains,
                        availableTags = tags,
                        loading = false,
                        error = null,
                    )
                } else {
                    mutableState.value = mutableState.value.copy(loading = false)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(loading = false, error = "METADATA_FAILED")
            }
        }
    }

    fun search(value: String) {
        mutableState.value = mutableState.value.copy(searchTerm = value)
        load(1)
    }

    fun filterDomain(value: String?) {
        mutableState.value = mutableState.value.copy(domain = value)
        load(1)
    }

    fun filterTags(value: List<String>) {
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
    is ShlinkApiException -> when (status) {
        401 -> "AUTH_FAILED"
        403 -> "PERMISSION_DENIED"
        404 -> "RESOURCE_NOT_FOUND"
        409 -> "CONFLICT"
        422 -> "OPERATION_REJECTED"
        429 -> "RATE_LIMITED"
        in 500..599 -> "SERVER_ERROR"
        in 400..499 -> "VALIDATION_FAILED"
        else -> fallback
    }
    else -> fallback
}
