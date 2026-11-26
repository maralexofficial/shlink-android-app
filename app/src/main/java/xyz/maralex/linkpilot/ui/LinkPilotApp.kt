package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile

@Composable
fun LinkPilotApp(
    connectionViewModel: ConnectionProfilesViewModel,
    shortUrlsViewModel: ShortUrlsViewModel,
) {
    val connectionState by connectionViewModel.state.collectAsState()
    when {
        connectionState.isLoading -> Box(
            Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) { CircularProgressIndicator() }
        connectionState.profiles.isEmpty() || connectionState.firstRunRequired -> FirstRunSetupScreen(
            viewModel = connectionViewModel,
            onComplete = connectionViewModel::completeFirstRun,
        )
        else -> MainNavigationShell(
            connectionViewModel = connectionViewModel,
            shortUrlsViewModel = shortUrlsViewModel,
            activeProfile = connectionState.profiles.firstOrNull { it.id == connectionState.activeProfileId },
        )
    }
}

private enum class AppDestination {
    DASHBOARD, SHORT_URLS, DOMAINS, TAGS, INSTANCE_MANAGER, INSTANCE_SETTINGS, SETTINGS,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainNavigationShell(
    connectionViewModel: ConnectionProfilesViewModel,
    shortUrlsViewModel: ShortUrlsViewModel,
    activeProfile: ConnectionProfile?,
) {
    var destination by remember { mutableStateOf(AppDestination.DASHBOARD) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val titles = mapOf(
        AppDestination.DASHBOARD to "Dashboard",
        AppDestination.SHORT_URLS to "Short URLs",
        AppDestination.DOMAINS to "Domains",
        AppDestination.TAGS to "Tags",
        AppDestination.INSTANCE_MANAGER to "Instanz-Manager",
        AppDestination.INSTANCE_SETTINGS to "Instanzeinstellungen",
        AppDestination.SETTINGS to "Einstellungen",
    )
    fun navigate(target: AppDestination) {
        destination = target
        scope.launch { drawerState.close() }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.fillMaxHeight().width(304.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surface,
                drawerContentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text("LINKPILOT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Shlink-Verwaltung", style = MaterialTheme.typography.titleLarge)
                    Text("Self-hosted. Unter deiner Kontrolle.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DrawerSectionLabel("ALLGEMEIN")
                DrawerItem("Dashboard", destination == AppDestination.DASHBOARD) { navigate(AppDestination.DASHBOARD) }
                DrawerItem("Instanz-Manager", destination == AppDestination.INSTANCE_MANAGER) { navigate(AppDestination.INSTANCE_MANAGER) }
                DrawerItem("Einstellungen", destination == AppDestination.SETTINGS) { navigate(AppDestination.SETTINGS) }
                if (activeProfile != null) {
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("AKTIVE INSTANZ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(activeProfile.name, style = MaterialTheme.typography.titleMedium)
                        Text(activeProfile.serverUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    DrawerSectionLabel("VERWALTUNG")
                    DrawerItem("Short URLs", destination == AppDestination.SHORT_URLS) { navigate(AppDestination.SHORT_URLS) }
                    DrawerItem("Domains", destination == AppDestination.DOMAINS) { navigate(AppDestination.DOMAINS) }
                    DrawerItem("Tags", destination == AppDestination.TAGS) { navigate(AppDestination.TAGS) }
                    DrawerItem("Instanzeinstellungen", destination == AppDestination.INSTANCE_SETTINGS) { navigate(AppDestination.INSTANCE_SETTINGS) }
                }
                Spacer(Modifier.weight(1f))
                Text("LINKPILOT  •  DARK MODE", Modifier.padding(24.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                            Text(titles[destination].orEmpty(), style = MaterialTheme.typography.titleLarge)
                            if (activeProfile != null && destination in listOf(AppDestination.DASHBOARD, AppDestination.SHORT_URLS, AppDestination.DOMAINS, AppDestination.TAGS, AppDestination.INSTANCE_SETTINGS)) {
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
            Box(Modifier.fillMaxSize().padding(padding)) {
                when (destination) {
                    AppDestination.DASHBOARD -> DashboardScreen(activeProfile, onNavigate = ::navigate)
                    AppDestination.SHORT_URLS -> ShortUrlsScreen(shortUrlsViewModel)
                    AppDestination.DOMAINS -> DomainsScreen(shortUrlsViewModel) {
                        shortUrlsViewModel.filterDomain(it)
                        navigate(AppDestination.SHORT_URLS)
                    }
                    AppDestination.TAGS -> TagsScreen(shortUrlsViewModel) {
                        shortUrlsViewModel.filterTags(listOf(it))
                        navigate(AppDestination.SHORT_URLS)
                    }
                    AppDestination.INSTANCE_MANAGER -> ConnectionProfilesContent(connectionViewModel)
                    AppDestination.INSTANCE_SETTINGS -> ConnectionProfilesContent(connectionViewModel)
                    AppDestination.SETTINGS -> SettingsScreen()
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(label: String) {
    Text(label, Modifier.padding(start = 28.dp, top = 14.dp, bottom = 6.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun DrawerItem(label: String, selected: Boolean, onClick: () -> Unit) {
    NavigationDrawerItem(
        label = { Text(label, style = MaterialTheme.typography.titleSmall) },
        selected = selected,
        onClick = onClick,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp).height(52.dp),
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedTextColor = MaterialTheme.colorScheme.primary,
            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
    )
}

@Composable
private fun DashboardScreen(
    profile: ConnectionProfile?,
    onNavigate: (AppDestination) -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Text("Deine Links. Deine Kontrolle.", style = MaterialTheme.typography.headlineMedium)
        Text("Verwalte deine Shlink-Instanz übersichtlich an einem Ort.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (profile != null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("AKTIVE INSTANZ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    Text(profile.serverUrl, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        Text("VERWALTEN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        DashboardAction("Short URLs", "Kurzlinks erstellen, durchsuchen und verwalten") { onNavigate(AppDestination.SHORT_URLS) }
        DashboardAction("Domains", "Verfügbare Domains und Standarddomain ansehen") { onNavigate(AppDestination.DOMAINS) }
        DashboardAction("Tags", "Tags deiner Kurzlinks ansehen und zum Filtern verwenden") { onNavigate(AppDestination.TAGS) }
    }
}

@Composable
private fun DashboardAction(title: String, description: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
