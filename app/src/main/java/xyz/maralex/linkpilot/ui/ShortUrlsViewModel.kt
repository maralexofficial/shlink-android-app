package xyz.maralex.linkpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    var state = kotlinx.coroutines.flow.MutableStateFlow(ShortUrlsUiState())
        private set
    private var loadJob: Job? = null

    fun load(page: Int = 1) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            state.value = state.value.copy(loading = true, error = null)
            try {
                val snapshot = getProfiles()
                val profileId = snapshot.activeProfileId
                val profile = snapshot.profiles.firstOrNull { it.id == profileId }
                if (profileId == null || profile == null) {
                    state.value = ShortUrlsUiState(loading = false, error = "NO_ACTIVE_PROFILE")
                    return@launch
                }
                val current = state.value
                val query = ShortUrlQuery(
                    page = page,
                    itemsPerPage = 20,
                    searchTerm = current.searchTerm,
                    tags = current.tags,
                    domain = current.domain,
                )
                val result = listShortUrls(profileId, query)
                val domains = metadata.domains(profileId)
                val tags = metadata.tags(profileId)
                if (getProfiles().activeProfileId != profileId) return@launch
                state.value = current.copy(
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
            } catch (_: Exception) {
                state.value = state.value.copy(loading = false, error = "LOAD_FAILED")
            }
        }
    }

    fun search(value: String) {
        state.value = state.value.copy(searchTerm = value)
        load(1)
    }

    fun filterDomain(value: String?) {
        state.value = state.value.copy(domain = value)
        load(1)
    }

    fun filterTags(value: List<String>) {
        state.value = state.value.copy(tags = value)
        load(1)
    }

    fun open(shortUrl: ShortUrl) {
        viewModelScope.launch {
            val profileId = state.value.profileId ?: return@launch
            try {
                val details = getShortUrl(profileId, shortUrl.shortCode, shortUrl.domain)
                if (getProfiles().activeProfileId == profileId) {
                    state.value = state.value.copy(selected = details, error = null)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                state.value = state.value.copy(error = "DETAIL_FAILED")
            }
        }
    }

    fun closeDetails() { state.value = state.value.copy(selected = null) }

    fun create(draft: ShortUrlDraft) = mutate {
        val profileId = requireNotNull(state.value.profileId)
        createShortUrl(profileId, draft)
    }

    fun update(shortCode: String, domain: String?, update: ShortUrlUpdate) = mutate {
        val profileId = requireNotNull(state.value.profileId)
        updateShortUrl(profileId, shortCode, update, domain)
    }

    fun delete(shortUrl: ShortUrl) {
        viewModelScope.launch {
            val profileId = state.value.profileId ?: return@launch
            state.value = state.value.copy(saving = true, error = null)
            try {
                deleteShortUrl(profileId, shortUrl.shortCode, shortUrl.domain)
                state.value = state.value.copy(saving = false, selected = null)
                load(state.value.page)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                state.value = state.value.copy(saving = false, error = "DELETE_FAILED")
            }
        }
    }

    private fun mutate(action: suspend () -> ShortUrl) {
        viewModelScope.launch {
            val profileId = state.value.profileId ?: return@launch
            state.value = state.value.copy(saving = true, error = null)
            try {
                action()
                if (getProfiles().activeProfileId == profileId) {
                    state.value = state.value.copy(saving = false, selected = null)
                    load(state.value.page)
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                state.value = state.value.copy(saving = false, error = "SAVE_FAILED")
            }
        }
    }
}
