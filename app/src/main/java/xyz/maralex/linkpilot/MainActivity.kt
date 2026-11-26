package xyz.maralex.linkpilot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.Factory
import xyz.maralex.linkpilot.core.data.connection.DataStoreConnectionProfileRepository
import xyz.maralex.linkpilot.core.data.connection.RetrofitShlinkConnectionTester
import xyz.maralex.linkpilot.core.data.shorturl.RetrofitShortUrlRepository
import xyz.maralex.linkpilot.domain.connection.*
import xyz.maralex.linkpilot.domain.shorturl.*
import xyz.maralex.linkpilot.ui.ConnectionProfilesViewModel
import xyz.maralex.linkpilot.ui.LinkPilotApp
import xyz.maralex.linkpilot.ui.ShortUrlsViewModel
import xyz.maralex.linkpilot.core.designsystem.LinkPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val profiles = DataStoreConnectionProfileRepository(applicationContext)
        val connectionTester = RetrofitShlinkConnectionTester()
        val shortUrls = RetrofitShortUrlRepository(profiles)
        val getProfiles = GetConnectionProfilesUseCase(profiles)
        val factory = object : Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val instance: ViewModel = when {
                    modelClass.isAssignableFrom(ConnectionProfilesViewModel::class.java) ->
                        ConnectionProfilesViewModel(
                            getProfilesUseCase = getProfiles,
                            saveProfileUseCase = SaveConnectionProfileUseCase(profiles),
                            deleteProfileUseCase = DeleteConnectionProfileUseCase(profiles),
                            setActiveProfileUseCase = SetActiveConnectionProfileUseCase(profiles),
                            testConnectionUseCase = TestConnectionUseCase(profiles, connectionTester),
                            testConnectionCandidateUseCase = TestConnectionCandidateUseCase(profiles, connectionTester),
                            testConnectionCandidateUseCase = TestConnectionCandidateUseCase(profiles, connectionTester),
                        )
                    modelClass.isAssignableFrom(ShortUrlsViewModel::class.java) ->
                        ShortUrlsViewModel(
                            getProfiles = getProfiles,
                            listShortUrls = ListShortUrlsUseCase(shortUrls),
                            getShortUrl = GetShortUrlUseCase(shortUrls),
                            createShortUrl = CreateShortUrlUseCase(shortUrls),
                            updateShortUrl = UpdateShortUrlUseCase(shortUrls),
                            deleteShortUrl = DeleteShortUrlUseCase(shortUrls),
                            metadata = GetShortUrlMetadataUseCase(shortUrls),
                        )
                    else -> throw IllegalArgumentException("Unknown ViewModel class.")
                }
                return instance as T
            }
        }
        val provider = ViewModelProvider(this, factory)
        val connectionViewModel = provider[ConnectionProfilesViewModel::class.java]
        val shortUrlsViewModel = provider[ShortUrlsViewModel::class.java]
        setContent {
            LinkPilotTheme(darkTheme = true) { LinkPilotApp(connectionViewModel, shortUrlsViewModel) }
        }
    }
}
