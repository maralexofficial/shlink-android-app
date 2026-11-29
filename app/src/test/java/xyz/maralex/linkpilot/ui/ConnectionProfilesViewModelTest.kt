package xyz.maralex.linkpilot.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import xyz.maralex.linkpilot.domain.connection.*

@OptIn(ExperimentalCoroutinesApi::class)
class ConnectionProfilesViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeProfiles
    private lateinit var tester: FakeTester
    private lateinit var viewModel: ConnectionProfilesViewModel
    private val invalidatedProfileIds = mutableListOf<String>()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        invalidatedProfileIds.clear()
        repository = FakeProfiles()
        tester = FakeTester()
        viewModel = ConnectionProfilesViewModel(
            GetConnectionProfilesUseCase(repository),
            SaveConnectionProfileUseCase(repository),
            DeleteConnectionProfileUseCase(repository),
            SetActiveConnectionProfileUseCase(repository),
            TestConnectionUseCase(repository, tester),
            TestConnectionCandidateUseCase(repository, tester),
            onProfileSaved = { invalidatedProfileIds += it },
            onProfileDeleted = { invalidatedProfileIds += it },
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun profileSaveAndDeleteInvalidateProfileScopedResources() = runTest(dispatcher) {
        advanceUntilIdle()

        viewModel.saveProfile("Primary", "https://shlink.example", "api-key")
        advanceUntilIdle()
        val profileId = viewModel.state.value.profiles.single().id
        assertEquals(listOf(profileId), invalidatedProfileIds)

        viewModel.deleteProfile(profileId)
        advanceUntilIdle()

        assertEquals(listOf(profileId, profileId), invalidatedProfileIds)
    }

    @Test
    fun immediatelyRepeatedSaveRequestsStartOnlyOneCandidateTestAndSave() = runTest(dispatcher) {
        advanceUntilIdle()
        val gate = CompletableDeferred<ConnectionTestResult>()
        tester.nextResult = gate

        viewModel.saveProfile("Primary", "https://shlink.example", "api-key")
        viewModel.saveProfile("Duplicate", "https://other.example", "other-key")
        runCurrent()

        assertEquals(1, tester.calls)
        assertEquals(true, viewModel.state.value.saving)
        viewModel.setActive("profile-existing")
        runCurrent()
        assertEquals(0, repository.activeChanges)

        gate.complete(ConnectionTestResult.Connected)
        advanceUntilIdle()

        assertEquals(1, repository.saveCalls)
        assertEquals(false, viewModel.state.value.saving)
    }

    @Test
    fun immediatelyRepeatedConnectionTestsStartOnlyOneRequest() = runTest(dispatcher) {
        advanceUntilIdle()
        viewModel.saveProfile("Primary", "https://shlink.example", "api-key")
        advanceUntilIdle()
        val profileId = viewModel.state.value.profiles.single().id
        val callsBeforeTest = tester.calls
        val gate = CompletableDeferred<ConnectionTestResult>()
        tester.nextResult = gate

        viewModel.testProfile(profileId)
        viewModel.testProfile(profileId)
        runCurrent()

        assertEquals(callsBeforeTest + 1, tester.calls)
        assertEquals(profileId, viewModel.state.value.testingProfileId)

        gate.complete(ConnectionTestResult.Connected)
        advanceUntilIdle()

        assertEquals(null, viewModel.state.value.testingProfileId)
        assertEquals(ConnectionTestResult.Connected, viewModel.state.value.testResults[profileId])
    }

    private class FakeTester : ShlinkConnectionTester {
        var calls = 0
        var nextResult: CompletableDeferred<ConnectionTestResult>? = null
        override suspend fun test(profile: ConnectionProfile, apiKey: String): ConnectionTestResult {
            calls++
            val pending = nextResult
            nextResult = null
            return pending?.await() ?: ConnectionTestResult.Connected
        }
    }

    private class FakeProfiles : ConnectionProfileRepository {
        private val profiles = mutableListOf<ConnectionProfile>()
        private var activeId: String? = null
        private val keys = mutableMapOf<String, String>()
        var saveCalls = 0
        var activeChanges = 0

        override suspend fun getProfiles(): List<ConnectionProfile> = profiles.toList()
        override suspend fun getProfile(profileId: String): ConnectionProfile? = profiles.firstOrNull { it.id == profileId }
        override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) {
            saveCalls++
            profiles.removeAll { it.id == profile.id }
            profiles += profile
            if (apiKey != null) keys[profile.id] = apiKey
            if (activeId == null) activeId = profile.id
        }
        override suspend fun deleteProfile(profileId: String) {
            profiles.removeAll { it.id == profileId }
            keys.remove(profileId)
            if (activeId == profileId) activeId = null
        }
        override suspend fun getActiveProfileId(): String? = activeId
        override suspend fun setActiveProfile(profileId: String?) {
            activeChanges++
            activeId = profileId
        }
        override suspend fun getApiKey(profileId: String): String? = keys[profileId]
    }
}
