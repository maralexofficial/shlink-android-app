package xyz.maralex.linkpilot.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult
import xyz.maralex.linkpilot.domain.connection.DeleteConnectionProfileUseCase
import xyz.maralex.linkpilot.domain.connection.GetConnectionProfilesUseCase
import xyz.maralex.linkpilot.domain.connection.SaveConnectionProfileUseCase
import xyz.maralex.linkpilot.domain.connection.SetActiveConnectionProfileUseCase
import xyz.maralex.linkpilot.domain.connection.TestConnectionUseCase
import xyz.maralex.linkpilot.domain.connection.TestConnectionCandidateUseCase

data class ConnectionProfilesUiState(
    val profiles: List<ConnectionProfile> = emptyList(),
    val activeProfileId: String? = null,
    val isLoading: Boolean = true,
    val firstRunRequired: Boolean = true,
    val saving: Boolean = false,
    val testingProfileId: String? = null,
    val testResults: Map<String, ConnectionTestResult> = emptyMap(),
    val draftTestResult: ConnectionTestResult? = null,
    val saveCompleted: Boolean = false,
    val editingProfileId: String? = null,
    val error: Boolean = false,
)

class ConnectionProfilesViewModel(
    private val getProfilesUseCase: GetConnectionProfilesUseCase,
    private val saveProfileUseCase: SaveConnectionProfileUseCase,
    private val deleteProfileUseCase: DeleteConnectionProfileUseCase,
    private val setActiveProfileUseCase: SetActiveConnectionProfileUseCase,
    private val testConnectionUseCase: TestConnectionUseCase,
    private val testConnectionCandidateUseCase: TestConnectionCandidateUseCase,
    private val onProfileSaved: (String) -> Unit = {},
    private val onProfileDeleted: (String) -> Unit = {},
) : ViewModel() {
    private val mutableState = MutableStateFlow(ConnectionProfilesUiState())
    val state: StateFlow<ConnectionProfilesUiState> = mutableState.asStateFlow()
    private var refreshJob: Job? = null
    private var refreshGeneration = 0L
    private var profileMutationInProgress = false

    init {
        refresh(initialLoad = true)
    }

    fun refresh(initialLoad: Boolean = false) {
        refreshJob?.cancel()
        val generation = ++refreshGeneration
        refreshJob = viewModelScope.launch {
            try {
                val snapshot = getProfilesUseCase()
                if (generation != refreshGeneration) return@launch
                mutableState.value = mutableState.value.copy(
                    profiles = snapshot.profiles,
                    activeProfileId = snapshot.activeProfileId,
                    isLoading = false,
                    firstRunRequired = if (initialLoad) snapshot.profiles.isEmpty()
                        else mutableState.value.firstRunRequired,
                    error = false,
                )
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                if (generation == refreshGeneration) {
                    mutableState.value = mutableState.value.copy(isLoading = false, error = true)
                }
            }
        }
    }

    fun completeFirstRun() {
        mutableState.value = mutableState.value.copy(firstRunRequired = false)
    }

    fun saveProfile(name: String, serverUrl: String, apiKey: String) {
        val editingId = synchronized(this) {
            if (profileMutationInProgress) return
            profileMutationInProgress = true
            mutableState.value = mutableState.value.copy(
                saving = true,
                error = false,
                draftTestResult = null,
                saveCompleted = false,
            )
            mutableState.value.editingProfileId
        }
        viewModelScope.launch {
            try {
                val result = testConnectionCandidateUseCase(name, serverUrl, apiKey, editingId)
                mutableState.value = mutableState.value.copy(draftTestResult = result)
                if (result != ConnectionTestResult.Connected) {
                    mutableState.value = mutableState.value.copy(saving = false)
                    return@launch
                }
                val saved = saveProfileUseCase(name, serverUrl, apiKey, editingId)
                onProfileSaved(saved.id)
                mutableState.value = mutableState.value.copy(
                    saving = false, editingProfileId = null, saveCompleted = true,
                    testResults = mutableState.value.testResults + (saved.id to ConnectionTestResult.Connected),
                )
                refresh()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(saving = false, error = true)
            } finally {
                synchronized(this@ConnectionProfilesViewModel) {
                    profileMutationInProgress = false
                    if (mutableState.value.saving) {
                        mutableState.value = mutableState.value.copy(saving = false)
                    }
                }
            }
        }
    }

    fun editProfile(profile: ConnectionProfile) {
        mutableState.value = mutableState.value.copy(editingProfileId = profile.id, error = false, draftTestResult = null, saveCompleted = false)
    }

    fun cancelEdit() {
        mutableState.value = mutableState.value.copy(editingProfileId = null, error = false, draftTestResult = null, saveCompleted = false)
    }

    fun setActive(profileId: String) {
        if (!reserveProfileMutation()) return
        viewModelScope.launch {
            try {
                setActiveProfileUseCase(profileId)
                refresh()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(error = true)
            } finally {
                releaseProfileMutation()
            }
        }
    }

    fun deleteProfile(profileId: String) {
        if (!reserveProfileMutation()) return
        viewModelScope.launch {
            try {
                deleteProfileUseCase(profileId)
                onProfileDeleted(profileId)
                mutableState.value = mutableState.value.copy(testResults = mutableState.value.testResults - profileId)
                refresh()
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                mutableState.value = mutableState.value.copy(error = true)
            } finally {
                releaseProfileMutation()
            }
        }
    }

    private fun reserveProfileMutation(): Boolean = synchronized(this) {
        if (profileMutationInProgress) return@synchronized false
        profileMutationInProgress = true
        true
    }

    private fun releaseProfileMutation() {
        synchronized(this) { profileMutationInProgress = false }
    }

    fun testProfile(profileId: String) {
        synchronized(this) {
            // The screen exposes one active test indicator; reserve it before launching
            // so rapid taps cannot start duplicate network tests.
            if (mutableState.value.testingProfileId != null) return
            mutableState.value = mutableState.value.copy(testingProfileId = profileId)
        }
        viewModelScope.launch {
            try {
                val result = try {
                    testConnectionUseCase(profileId)
                } catch (exception: CancellationException) {
                    throw exception
                } catch (_: Exception) {
                    ConnectionTestResult.NetworkError
                }
                mutableState.value = mutableState.value.copy(
                    testResults = mutableState.value.testResults + (profileId to result),
                )
            } finally {
                synchronized(this@ConnectionProfilesViewModel) {
                    if (mutableState.value.testingProfileId == profileId) {
                        mutableState.value = mutableState.value.copy(testingProfileId = null)
                    }
                }
            }
        }
    }
}
