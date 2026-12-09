package xyz.maralex.linkpilot

import android.os.Bundle
import java.io.File
import androidx.activity.ComponentActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
import xyz.maralex.linkpilot.ui.UrlPreviewCachePolicy
import xyz.maralex.linkpilot.core.designsystem.LinkPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val appPreferences = AppPreferences(applicationContext)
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
                            onProfileSaved = shortUrls::invalidateProfile,
                            onProfileDeleted = { profileId ->
                                shortUrls.invalidateProfile(profileId)
                                UrlPreviewCachePolicy.clearCache(File(applicationContext.cacheDir, "url-previews"))
                            },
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
            val themeMode by appPreferences.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
            val systemIsDark = isSystemInDarkTheme()
            val appLanguage by appPreferences.appLanguage.collectAsState(initial = AppLanguage.SYSTEM)
            val fontSize by appPreferences.fontSize.collectAsState(initial = FontSize.STANDARD)
            val shortUrlDisplaySettings by appPreferences.shortUrlDisplaySettings.collectAsState(initial = ShortUrlDisplaySettings())
            val localeCode = appLanguage.resolve(resources.configuration.locales[0].language)
            val localeStrings = androidx.compose.runtime.remember(localeCode) {
                LocaleStrings.load(assets, localeCode)
            }
            val scope = rememberCoroutineScope()
            LinkPilotTheme(darkTheme = themeMode.isDark(systemIsDark), fontSize = fontSize) {
                CompositionLocalProvider(LocalLocaleStrings provides localeStrings) {
                LinkPilotApp(
                    connectionViewModel = connectionViewModel,
                    shortUrlsViewModel = shortUrlsViewModel,
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    fontSize = fontSize,
                    shortUrlDisplaySettings = shortUrlDisplaySettings,
                    localeStrings = localeStrings,
                    onAppLanguageChange = { selected -> scope.launch { appPreferences.setAppLanguage(selected) } },
                    onThemeModeChange = { selected -> scope.launch { appPreferences.setThemeMode(selected) } },
                    onFontSizeChange = { selected -> scope.launch { appPreferences.setFontSize(selected) } },
                    onShortUrlLayoutChange = { selected -> scope.launch { appPreferences.setShortUrlLayout(selected) } },
                    onShortUrlPreviewsChange = { enabled -> scope.launch { appPreferences.setShortUrlPreviewsEnabled(enabled) } },
                    onShortUrlItemsPerPageChange = { count -> scope.launch { appPreferences.setShortUrlItemsPerPage(count) } },
                )
                }
            }
        }
    }
}
