package xyz.maralex.linkpilot.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertExists
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileRepository
import xyz.maralex.linkpilot.domain.connection.GetConnectionProfilesUseCase
import xyz.maralex.linkpilot.domain.shorturl.*

@RunWith(AndroidJUnit4::class)
class ShortUrlsScreenTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showsShortUrlScreenAndPromptsForAnActiveConnection() {
        val profiles = EmptyProfiles()
        val shortUrls = EmptyShortUrls()
        val viewModel = ShortUrlsViewModel(
            GetConnectionProfilesUseCase(profiles),
            ListShortUrlsUseCase(shortUrls),
            GetShortUrlUseCase(shortUrls),
            CreateShortUrlUseCase(shortUrls),
            UpdateShortUrlUseCase(shortUrls),
            DeleteShortUrlUseCase(shortUrls),
            GetShortUrlMetadataUseCase(shortUrls),
        )

        compose.setContent { ShortUrlsScreen(viewModel) }

        compose.onNodeWithText("Kurz-URLs und Ziel-URLs suchen").assertExists()
        compose.onNodeWithText("Bitte zuerst ein aktives Verbindungsprofil einrichten.").assertExists()
    }

    private class EmptyProfiles : ConnectionProfileRepository {
        override suspend fun getProfiles(): List<ConnectionProfile> = emptyList()
        override suspend fun getProfile(profileId: String): ConnectionProfile? = null
        override suspend fun saveProfile(profile: ConnectionProfile, apiKey: String?) = Unit
        override suspend fun deleteProfile(profileId: String) = Unit
        override suspend fun getActiveProfileId(): String? = null
        override suspend fun setActiveProfile(profileId: String?) = Unit
        override suspend fun getApiKey(profileId: String): String? = null
    }

    private class EmptyShortUrls : ShortUrlRepository {
        override suspend fun list(profileId: String, query: ShortUrlQuery) =
            ShortUrlPage(emptyList(), ShortUrlPagination(1, 0, 20, 0, 0))
        override suspend fun get(profileId: String, shortCode: String, domain: String?) = error("Not used")
        override suspend fun create(profileId: String, draft: ShortUrlDraft) = error("Not used")
        override suspend fun update(profileId: String, shortCode: String, update: ShortUrlUpdate, domain: String?) = error("Not used")
        override suspend fun delete(profileId: String, shortCode: String, domain: String?) = Unit
        override suspend fun getDomains(profileId: String) = emptyList<ShlinkDomain>()
        override suspend fun getTags(profileId: String) = emptyList<String>()
    }
}
