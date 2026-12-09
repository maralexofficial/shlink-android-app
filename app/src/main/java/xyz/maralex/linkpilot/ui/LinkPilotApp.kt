package xyz.maralex.linkpilot.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import xyz.maralex.linkpilot.AppLanguage
import xyz.maralex.linkpilot.FontSize
import xyz.maralex.linkpilot.LocaleStrings
import xyz.maralex.linkpilot.ShortUrlDisplaySettings
import xyz.maralex.linkpilot.ShortUrlLayout
import xyz.maralex.linkpilot.ThemeMode

@Composable
fun LinkPilotApp(
    connectionViewModel: ConnectionProfilesViewModel,
    shortUrlsViewModel: ShortUrlsViewModel,
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    fontSize: FontSize,
    localeStrings: LocaleStrings,
    shortUrlDisplaySettings: ShortUrlDisplaySettings,
    onShortUrlLayoutChange: (ShortUrlLayout) -> Unit,
    onShortUrlPreviewsChange: (Boolean) -> Unit,
    onShortUrlItemsPerPageChange: (Int) -> Unit,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onFontSizeChange: (FontSize) -> Unit,
) {
    val strings = xyz.maralex.linkpilot.LocalLocaleStrings.current
    val connectionState by connectionViewModel.state.collectAsState()
    val isOnline = rememberNetworkAvailability()

    when {
        connectionState.isLoading -> StartupStatusScreen(
            title = strings["common.starting"],
            message = strings["common.loadingProfiles"],
            loading = true,
            onRetry = {},
        )
        connectionState.error && connectionState.profiles.isEmpty() -> StartupStatusScreen(
            title = strings["common.profilesLoadFailed"],
            message = strings["common.profilesLoadFailedDescription"],
            loading = false,
            onRetry = { connectionViewModel.refresh() },
        )
        connectionState.profiles.isEmpty() || connectionState.firstRunRequired -> FirstRunSetupScreen(
            viewModel = connectionViewModel,
            onComplete = connectionViewModel::completeFirstRun,
        )
        else -> MainNavigationShell(
            connectionViewModel = connectionViewModel,
            shortUrlsViewModel = shortUrlsViewModel,
            isOnline = isOnline,
            onRetry = { connectionViewModel.refresh(); shortUrlsViewModel.load() },
            activeProfile = connectionState.profiles.firstOrNull { it.id == connectionState.activeProfileId },
            themeMode = themeMode,
            appLanguage = appLanguage,
            fontSize = fontSize,
            localeStrings = localeStrings,
            shortUrlDisplaySettings = shortUrlDisplaySettings,
            onShortUrlLayoutChange = onShortUrlLayoutChange,
            onShortUrlPreviewsChange = onShortUrlPreviewsChange,
            onShortUrlItemsPerPageChange = onShortUrlItemsPerPageChange,
            onAppLanguageChange = onAppLanguageChange,
            onThemeModeChange = onThemeModeChange,
            onFontSizeChange = onFontSizeChange,
        )
    }
}
