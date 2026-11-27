package xyz.maralex.linkpilot.core.data.connection

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith
import java.util.UUID
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile

@RunWith(AndroidJUnit4::class)
class DataStoreConnectionProfileRepositoryTest {
    @Test
    fun savesReadsAndDeletesEncryptedCredentialWithProfile() = runBlocking {
        val repository = DataStoreConnectionProfileRepository(
            InstrumentationRegistry.getInstrumentation().targetContext,
        )
        val profileId = UUID.randomUUID().toString()
        val profile = ConnectionProfile(
            id = profileId,
            name = "Credential lifecycle test",
            serverUrl = "https://shlink.example.test",
        )
        val apiKey = "linkpilot-test-" + UUID.randomUUID()

        repository.saveProfile(profile, apiKey)
        repository.setActiveProfile(profileId)

        assertEquals(profile, repository.getProfile(profileId))
        assertEquals(apiKey, repository.getApiKey(profileId))

        repository.deleteProfile(profileId)

        assertNull(repository.getProfile(profileId))
        assertNull(repository.getApiKey(profileId))
        assertNull(repository.getActiveProfileId())
    }

    @Test
    fun rejectsSelectingAnUnknownProfile() = runBlocking {
        val repository = DataStoreConnectionProfileRepository(
            InstrumentationRegistry.getInstrumentation().targetContext,
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.setActiveProfile("missing-${UUID.randomUUID()}") }
        }
    }

    @Test
    fun rejectsCreatingProfileWithoutApiKey() = runBlocking {
        val repository = DataStoreConnectionProfileRepository(
            InstrumentationRegistry.getInstrumentation().targetContext,
        )
        val profile = ConnectionProfile(
            id = UUID.randomUUID().toString(),
            name = "Missing credential test",
            serverUrl = "https://shlink.example.test",
        )
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { repository.saveProfile(profile, null) }
        }
        assertNull(repository.getProfile(profile.id))
    }
}
