package xyz.maralex.linkpilot.domain.connection

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class TestConnectionUseCaseTest {
    @Test
    fun passesProfileSpecificCredentialToConnectionTester() = runBlocking {
        val profile = ConnectionProfile("profile-a", "Admin", "https://shlink.example.com")
        var receivedProfile: ConnectionProfile? = null
        var receivedApiKey: String? = null
        val repository = FakeConnectionProfileRepository(profile, "admin-secret")
        val tester = ShlinkConnectionTester { selectedProfile, apiKey ->
            receivedProfile = selectedProfile
            receivedApiKey = apiKey
            ConnectionTestResult.Connected
        }

        val result = TestConnectionUseCase(repository, tester)("profile-a")

        assertEquals(ConnectionTestResult.Connected, result)
        assertEquals(profile, receivedProfile)
        assertEquals("admin-secret", receivedApiKey)
    }

    @Test
    fun returnsUnauthorizedWhenProfileHasNoStoredCredential() = runBlocking {
        val profile = ConnectionProfile("profile-a", "Read only", "https://shlink.example.com")
        val repository = FakeConnectionProfileRepository(profile, null)
        var testerCalled = false
        val tester = ShlinkConnectionTester { _, _ ->
            testerCalled = true
            ConnectionTestResult.Connected
        }

        val result = TestConnectionUseCase(repository, tester)("profile-a")

        assertEquals(ConnectionTestResult.Unauthorized, result)
        assertEquals(false, testerCalled)
    }

    @Test
    fun doesNotReuseCredentialFromAnotherProfile() = runBlocking {
        val first = ConnectionProfile("profile-a", "Admin", "https://shlink.example.com")
        val second = ConnectionProfile("profile-b", "Limited", "https://shlink.example.com")
        val repository = object : ConnectionProfileRepository {
            override suspend fun getProfiles() = listOf(first, second)
            override suspend fun getProfile(profileId: String) = listOf(first, second).firstOrNull { it.id == profileId }
            override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) = Unit
            override suspend fun deleteProfile(profileId: String) = Unit
            override suspend fun getActiveProfileId(): String? = "profile-b"
            override suspend fun setActiveProfile(profileId: String?) = Unit
            override suspend fun getApiKey(profileId: String) =
                when (profileId) {
                    "profile-a" -> "admin-secret"
                    "profile-b" -> "limited-secret"
                    else -> null
                }
        }
        var receivedApiKey: String? = null
        val tester = ShlinkConnectionTester { _, apiKey ->
            receivedApiKey = apiKey
            ConnectionTestResult.Connected
        }

        TestConnectionUseCase(repository, tester)("profile-b")

        assertEquals("limited-secret", receivedApiKey)
    }

    private class FakeConnectionProfileRepository(
        private val profile: ConnectionProfile,
        private val apiKey: String?,
    ) : ConnectionProfileRepository {
        override suspend fun getProfiles() = listOf(profile)
        override suspend fun getProfile(profileId: String) = profile.takeIf { it.id == profileId }
        override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) = Unit
        override suspend fun deleteProfile(profileId: String) = Unit
        override suspend fun getActiveProfileId(): String? = profile.id
        override suspend fun setActiveProfile(profileId: String?) = Unit
        override suspend fun getApiKey(profileId: String) = apiKey.takeIf { profileId == profile.id }
    }
}
