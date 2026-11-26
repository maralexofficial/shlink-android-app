package xyz.maralex.linkpilot.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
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
        connectionState.isLoading -> Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
            CircularProgressIndicator()
        }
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
    var backStack by remember(activeProfile?.id) {
        mutableStateOf(
            listOf(if (activeProfile == null) AppDestination.INSTANCE_MANAGER else AppDestination.DASHBOARD),
        )
    }
    val destination = backStack.last()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    // Keep an in-app back destination available even if a screen was reached
    // through a state-restoring or deep-navigation path that did not populate
    // the local stack. Only the actual root destination is allowed to finish
    // the Activity through the platform back dispatcher.
    val hasInAppBackTarget = backStack.size > 1 ||
        (activeProfile != null && destination != AppDestination.DASHBOARD)
    BackHandler(enabled = drawerState.isOpen || hasInAppBackTarget) {
        when {
            drawerState.isOpen -> scope.launch { drawerState.close() }
            backStack.size > 1 -> backStack = backStack.dropLast(1)
            activeProfile != null && destination != AppDestination.DASHBOARD ->
                backStack = listOf(AppDestination.DASHBOARD)
        }
    }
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
        if (backStack.lastOrNull() != target) {
            backStack = backStack + target
        }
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
                    Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text("LINKPILOT", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text("Deine Shlink-Verwaltung", style = MaterialTheme.typography.titleLarge)
                    Text("Self-hosted. Unter deiner Kontrolle.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DrawerSectionLabel("APP")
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
                    DrawerItem("Dashboard", destination == AppDestination.DASHBOARD) { navigate(AppDestination.DASHBOARD) }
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
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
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
                    AppDestination.INSTANCE_SETTINGS -> InstanceSettingsScreen(activeProfile) {
                        navigate(AppDestination.INSTANCE_MANAGER)
                    }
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
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 280.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Deine Links. Deine Kontrolle.", style = MaterialTheme.typography.headlineMedium)
                Text("Alles für deine Shlink-Instanz an einem Ort.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (profile != null) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text("AKTIVE INSTANZ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(profile.name, style = MaterialTheme.typography.titleLarge)
                        Text(profile.serverUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
        item { DashboardAction("Short URLs", "Kurzlinks erstellen, durchsuchen und verwalten", "↗") { onNavigate(AppDestination.SHORT_URLS) } }
        item { DashboardAction("Domains", "Verfügbare Domains ansehen und auswählen", "◎") { onNavigate(AppDestination.DOMAINS) } }
        item { DashboardAction("Tags", "Kurzlinks thematisch organisieren", "#") { onNavigate(AppDestination.TAGS) } }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Instanz konfigurieren", style = MaterialTheme.typography.titleMedium)
                        Text("Verbindungsprofil und API-Zugang verwalten.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    SecondaryActionButton(onClick = { onNavigate(AppDestination.INSTANCE_SETTINGS) }) { Text("Öffnen") }
                }
            }
        }
    }
}

@Composable
private fun DashboardAction(title: String, description: String, glyph: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(glyph, style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
            Text(title, style = MaterialTheme.typography.titleLarge)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SecondaryActionButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text("Bereich öffnen  →") }
        }
    }
}

@Composable
private fun InstanceSettingsScreen(profile: ConnectionProfile?, onManageInstances: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Verbindungsdetails dieser Instanz.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (profile != null) {
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("AKTIVES PROFIL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    Text(profile.serverUrl, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("API-Zugang", style = MaterialTheme.typography.titleSmall)
                    Text("Der API-Key wird geschützt gespeichert und aus Sicherheitsgründen nicht angezeigt.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        OutlinedButton(onClick = onManageInstances) { Text("Profile im Instanz-Manager bearbeiten") }
    }
}
