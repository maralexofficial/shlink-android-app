package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import xyz.maralex.linkpilot.AppLanguage
import xyz.maralex.linkpilot.LocaleStrings
import xyz.maralex.linkpilot.ShortUrlDisplaySettings
import xyz.maralex.linkpilot.ShortUrlLayout
import xyz.maralex.linkpilot.ThemeMode
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MainNavigationShell(
    connectionViewModel: ConnectionProfilesViewModel,
    shortUrlsViewModel: ShortUrlsViewModel,
    isOnline: Boolean,
    onRetry: () -> Unit,
    activeProfile: ConnectionProfile?,
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    localeStrings: LocaleStrings,
    shortUrlDisplaySettings: ShortUrlDisplaySettings,
    onShortUrlLayoutChange: (ShortUrlLayout) -> Unit,
    onShortUrlPreviewsChange: (Boolean) -> Unit,
    onShortUrlItemsPerPageChange: (Int) -> Unit,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val strings = xyz.maralex.linkpilot.LocalLocaleStrings.current
    var navigationState by remember(activeProfile?.id) {
        mutableStateOf(AppNavigationState.root(hasActiveProfile = activeProfile != null))
    }
    val destination = navigationState.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    LinkPilotBackHandler(
        drawerState = drawerState,
        canNavigateBack = navigationState.canGoBack,
        onNavigateBack = { navigationState = navigationState.pop() },
    )
    val titles = mapOf(
        AppDestination.DASHBOARD to strings["navigation.dashboard"],
        AppDestination.SHORT_URLS to strings["navigation.shortUrls"],
        AppDestination.DOMAINS to strings["navigation.domains"],
        AppDestination.TAGS to strings["navigation.tags"],
        AppDestination.INSTANCE_MANAGER to strings["navigation.instanceManager"],
        AppDestination.INSTANCE_SETTINGS to strings["navigation.instanceSettings"],
        AppDestination.SETTINGS to strings["navigation.settings"],
    )
    fun navigate(target: AppDestination) {
        if (navigationState.current != target) {
            navigationState = navigationState.navigate(target)
        }
        scope.launch { drawerState.close() }
    }

    AppNavigationDrawer(
        drawerState = drawerState,
        activeProfile = activeProfile,
        destination = destination,
        onNavigate = ::navigate,
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(1.dp)) {
                            Text(titles[destination].orEmpty(), style = MaterialTheme.typography.titleLarge)
                            if (activeProfile != null && destination in listOf(
                                    AppDestination.DASHBOARD,
                                    AppDestination.SHORT_URLS,
                                    AppDestination.DOMAINS,
                                    AppDestination.TAGS,
                                    AppDestination.INSTANCE_SETTINGS,
                                )
                            ) {
                                Text(activeProfile.name, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Text("☰", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                    ),
                )
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (!isOnline) OfflineStatusBanner(onRetry = onRetry)
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (destination) {
                        AppDestination.DASHBOARD -> DashboardScreen(activeProfile, onNavigate = ::navigate)
                        AppDestination.SHORT_URLS -> ShortUrlsScreen(shortUrlsViewModel, shortUrlDisplaySettings)
                        AppDestination.DOMAINS -> DomainsScreen(shortUrlsViewModel) {
                            shortUrlsViewModel.filterDomain(it)
                            navigate(AppDestination.SHORT_URLS)
                        }
                        AppDestination.TAGS -> TagsScreen(shortUrlsViewModel) {
                            shortUrlsViewModel.filterTags(listOf(it))
                            navigate(AppDestination.SHORT_URLS)
                        }
                        AppDestination.INSTANCE_MANAGER -> ConnectionProfilesContent(connectionViewModel)
                        AppDestination.INSTANCE_SETTINGS -> InstanceSettingsScreen(activeProfile) {
                            navigate(AppDestination.INSTANCE_MANAGER)
                        }
                        AppDestination.SETTINGS -> SettingsScreen(
                            themeMode,
                            onThemeModeChange,
                            appLanguage,
                            onAppLanguageChange,
                            shortUrlDisplaySettings,
                            onShortUrlLayoutChange,
                            onShortUrlPreviewsChange,
                            onShortUrlItemsPerPageChange,
                            localeStrings,
                        )
                    }
                }
            }
        }
    }
}
