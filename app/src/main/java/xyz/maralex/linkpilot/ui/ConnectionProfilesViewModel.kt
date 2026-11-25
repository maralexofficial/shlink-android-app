package xyz.maralex.linkpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileValidator
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult
import xyz.maralex.linkpilot.domain.connection.TestConnectionUseCase

data class ConnectionProfilesUiState(
    val profiles: List<ConnectionProfile> = emptyList(),
    val activeProfileId: String? = null,
    val isLoading: Boolean = true,
    val saving: Boolean = false,
    val testingProfileId: String? = null,
    val testResults: Map<String, ConnectionTestResult> = emptyMap(),
    val editingProfileId: String? = null,
    val error: Boolean = false,
)

class ConnectionProfilesViewModel(
    private val repository: ConnectionProfileRepository,
    private val testConnection: TestConnectionUseCase,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ConnectionProfilesUiState())
    val state: StateFlow<ConnectionProfilesUiState> = mutableState.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            runCatching {
                repository.getProfiles() to repository.getActiveProfileId()
            }.onSuccess { (profiles, activeId) ->
                mutableState.value = mutableState.value.copy(
                    profiles = profiles,
                    activeProfileId = activeId,
                    isLoading = false,
                    error = false,
                )
            }.onFailure {
                if (it is CancellationException) throw it
                mutableState.value = mutableState.value.copy(isLoading = false, error = true)
            }
        }
    }

    fun saveProfile(name: String, serverUrl: String, apiKey: String) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(saving = true, error = false)
            try {
                val editingId = mutableState.value.editingProfileId
                val profile = if (editingId == null) {
                    ConnectionProfileValidator.create(name, serverUrl)
                } else {
                    val existing = repository.getProfile(editingId)
                        ?: throw IllegalArgumentException("Connection profile no longer exists.")
                    existing.copy(
                        name = name.trim().also {
                            require(it.isNotEmpty() && it.length <= 80)
                        },
                        serverUrl = ConnectionProfileValidator.normalizeServerUrl(serverUrl),
                    )
                }
                repository.saveProfile(profile, apiKey.takeIf(String::isNotBlank))
                mutableState.value = mutableState.value.copy(
                    saving = false,
                    editingProfileId = null,
                    testResults = mutableState.value.testResults - profile.id,
                )
                refresh()
            } catch (exception: Exception) {
                if (exception is CancellationException) throw exception
                mutableState.value = mutableState.value.copy(saving = false, error = true)
            }
        }
    }

    fun editProfile(profile: ConnectionProfile) {
        mutableState.value = mutableState.value.copy(editingProfileId = profile.id, error = false)
    }

    fun cancelEdit() {
        mutableState.value = mutableState.value.copy(editingProfileId = null, error = false)
    }

    fun setActive(profileId: String) {
        viewModelScope.launch {
            runCatching { repository.setActiveProfile(profileId) }
                .onSuccess { refresh() }
                .onFailure {
                    if (it is CancellationException) throw it
                    mutableState.value = mutableState.value.copy(error = true)
                }
        }
    }

    fun deleteProfile(profileId: String) {
        viewModelScope.launch {
            runCatching { repository.deleteProfile(profileId) }
                .onSuccess {
                    mutableState.value = mutableState.value.copy(testResults = mutableState.value.testResults - profileId)
                    refresh()
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    mutableState.value = mutableState.value.copy(error = true)
                }
        }
    }

    fun testProfile(profileId: String) {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(testingProfileId = profileId)
            val result = try {
                testConnection(profileId)
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                ConnectionTestResult.NetworkError
            }
            mutableState.value = mutableState.value.copy(
                testingProfileId = null,
                testResults = mutableState.value.testResults + (profileId to result),
            )
        }
    }
}
