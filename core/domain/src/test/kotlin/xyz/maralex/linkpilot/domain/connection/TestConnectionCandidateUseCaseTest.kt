package xyz.maralex.linkpilot.domain.connection

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TestConnectionCandidateUseCaseTest {
    @Test
    fun testsNewCandidateWithoutPersistingProfile() = runBlocking {
        var saved = false
        var received: ConnectionProfile? = null
        var receivedKey: String? = null
        val repository = FakeRepository(onSave = { saved = true })
        val useCase = TestConnectionCandidateUseCase(repository, ShlinkConnectionTester { profile, key ->
            received = profile
            receivedKey = key
            ConnectionTestResult.Connected
        })

        val result = useCase("Production", "https://shlink.example.com", "candidate-key")

        assertEquals(ConnectionTestResult.Connected, result)
        assertEquals("Production", received?.name)
        assertEquals("https://shlink.example.com", received?.serverUrl)
        assertEquals("candidate-key", receivedKey)
        assertFalse(saved)
    }

    @Test
    fun reusesStoredCredentialWhenEditingWithoutReplacingKey() = runBlocking {
        val existing = ConnectionProfile("profile-1", "Old name", "https://old.example.com")
        var receivedKey: String? = null
        var receivedProfile: ConnectionProfile? = null
        val repository = FakeRepository(existing = existing, storedKey = "existing-key")
        val useCase = TestConnectionCandidateUseCase(repository, ShlinkConnectionTester { profile, key ->
            receivedProfile = profile
            receivedKey = key
            ConnectionTestResult.Connected
        })

        val result = useCase("Renamed", "https://new.example.com", "", "profile-1")

        assertEquals(ConnectionTestResult.Connected, result)
        assertEquals("existing-key", receivedKey)
        assertEquals("profile-1", receivedProfile?.id)
        assertEquals("https://new.example.com", receivedProfile?.serverUrl)
    }

    @Test
    fun rejectsInvalidCandidateBeforeCallingTester() = runBlocking {
        var testerCalled = false
        val useCase = TestConnectionCandidateUseCase(FakeRepository(), ShlinkConnectionTester { _, _ ->
            testerCalled = true
            ConnectionTestResult.Connected
        })

        val result = useCase("Invalid", "http://shlink.example.com", "key")

        assertEquals(ConnectionTestResult.Unreachable, result)
        assertFalse(testerCalled)
    }

    @Test
    fun returnsUnauthorizedWhenNewCandidateHasNoKey() = runBlocking {
        var testerCalled = false
        val useCase = TestConnectionCandidateUseCase(FakeRepository(), ShlinkConnectionTester { _, _ ->
            testerCalled = true
            ConnectionTestResult.Connected
        })

        val result = useCase("Production", "https://shlink.example.com", "")

        assertEquals(ConnectionTestResult.Unauthorized, result)
        assertFalse(testerCalled)
    }

    private class FakeRepository(
        private val onSave: () -> Unit = {},
        private val existing: ConnectionProfile? = null,
        private val storedKey: String? = null,
    ) : ConnectionProfileRepository {
        override suspend fun getProfiles() = listOfNotNull(existing)
        override suspend fun getProfile(profileId: String) = existing?.takeIf { it.id == profileId }
        override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) { onSave() }
        override suspend fun deleteProfile(profileId: String) = Unit
        override suspend fun getActiveProfileId(): String? = existing?.id
        override suspend fun setActiveProfile(profileId: String?) = Unit
        override suspend fun getApiKey(profileId: String): String? = storedKey
    }
}
