package xyz.maralex.linkpilot.core.data.shorturl

import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.shorturl.ShortUrlQuery

class ProfileScopedShlinkApiFactoryTest {
    @Test
    fun parallelRequestsKeepCredentialsIsolatedByProfile() = runBlocking {
        MockWebServer().use { serverA ->
            MockWebServer().use { serverB ->
                serverA.enqueue(emptyListResponse())
                serverB.enqueue(emptyListResponse())
                val profiles = MutableProfiles(
                    mapOf(
                        "profile-a" to ProfileState(ConnectionProfile("profile-a", "A", serverA.url("/").toString().trimEnd('/')), "key-a"),
                        "profile-b" to ProfileState(ConnectionProfile("profile-b", "B", serverB.url("/").toString().trimEnd('/')), "key-b"),
                    ),
                )
                val repository = RetrofitShortUrlRepository(profiles)

                val requestA = async { repository.list("profile-a", ShortUrlQuery()) }
                val requestB = async { repository.list("profile-b", ShortUrlQuery()) }
                requestA.await()
                requestB.await()

                assertEquals("key-a", serverA.takeRequest().getHeader("X-Api-Key"))
                assertEquals("key-b", serverB.takeRequest().getHeader("X-Api-Key"))
            }
        }
    }

    @Test
    fun changingProfileUrlAndCredentialRebuildsItsClient() = runBlocking {
        MockWebServer().use { originalServer ->
            MockWebServer().use { replacementServer ->
                originalServer.enqueue(emptyListResponse())
                replacementServer.enqueue(emptyListResponse())
                val profiles = MutableProfiles(
                    mapOf(
                        "profile-a" to ProfileState(
                            ConnectionProfile("profile-a", "A", originalServer.url("/").toString().trimEnd('/')),
                            "old-key",
                        ),
                    ),
                )
                val repository = RetrofitShortUrlRepository(profiles)

                repository.list("profile-a", ShortUrlQuery())
                profiles.update(
                    "profile-a",
                    ProfileState(
                        ConnectionProfile("profile-a", "A", replacementServer.url("/").toString().trimEnd('/')),
                        "new-key",
                    ),
                )
                repository.list("profile-a", ShortUrlQuery())

                assertEquals("old-key", originalServer.takeRequest().getHeader("X-Api-Key"))
                assertEquals("new-key", replacementServer.takeRequest().getHeader("X-Api-Key"))
            }
        }
    }

    @Test
    fun missingProfileInvalidatesCachedClientBeforeProfileIsRecreated() = runBlocking {
        MockWebServer().use { server ->
            server.enqueue(emptyListResponse())
            server.enqueue(emptyListResponse())
            val state = ProfileState(
                ConnectionProfile("profile-a", "A", server.url("/").toString().trimEnd('/')),
                "key-a",
            )
            val profiles = MutableProfiles(mapOf("profile-a" to state))
            val repository = RetrofitShortUrlRepository(profiles)

            repository.list("profile-a", ShortUrlQuery())
            profiles.remove("profile-a")
            val missing = runCatching { repository.list("profile-a", ShortUrlQuery()) }.exceptionOrNull()
            assertTrue(missing is IllegalArgumentException)

            profiles.update("profile-a", state)
            repository.list("profile-a", ShortUrlQuery())

            assertEquals(0, server.takeRequest().sequenceNumber)
            assertEquals(0, server.takeRequest().sequenceNumber)
        }
    }

    private fun emptyListResponse() = MockResponse().setResponseCode(200).setBody(
        """{"shortUrls":{"data":[],"pagination":{"currentPage":1,"pagesCount":0,"itemsPerPage":20,"itemsInCurrentPage":0,"totalItems":0}}}""",
    )

    private data class ProfileState(val profile: ConnectionProfile, val apiKey: String)

    private class MutableProfiles(initial: Map<String, ProfileState>) : ConnectionProfileRepository {
        private val states = initial.toMutableMap()

        fun update(id: String, state: ProfileState) { states[id] = state }
        fun remove(id: String) { states.remove(id) }

        override suspend fun getProfiles() = states.values.map { it.profile }
        override suspend fun getProfile(profileId: String) = states[profileId]?.profile
        override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) {
            if (apiKey != null) states[profile.id] = ProfileState(profile, apiKey)
        }
        override suspend fun deleteProfile(profileId: String) { states.remove(profileId) }
        override suspend fun getActiveProfileId(): String? = states.keys.firstOrNull()
        override suspend fun setActiveProfile(profileId: String?) = Unit
        override suspend fun getApiKey(profileId: String): String? = states[profileId]?.apiKey
    }
}
