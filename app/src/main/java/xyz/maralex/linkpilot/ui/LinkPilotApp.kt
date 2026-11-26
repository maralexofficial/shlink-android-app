package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.*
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
            modifier = Modifier.fillMaxSize(),
            contentAlignment = androidx.compose.ui.Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
        connectionState.profiles.isEmpty() || connectionState.firstRunRequired -> FirstRunSetupScreen(
            viewModel = connectionViewModel,
            onComplete = connectionViewModel::completeFirstRun,
        )
        else -> MainNavigationShell(
            connectionViewModel = connectionViewModel,
            shortUrlsViewModel = shortUrlsViewModel,
            activeProfile = connectionState.profiles.firstOrNull {
                it.id == connectionState.activeProfileId
            },
        )
    }
}

private enum class AppDestination {
    INSTANCE_MANAGER,
    SETTINGS,
    DASHBOARD,
    SHORT_URLS,
    INSTANCE_SETTINGS,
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

    val title = when (destination) {
        AppDestination.INSTANCE_MANAGER -> "Instanz-Manager"
        AppDestination.SETTINGS -> "Einstellungen"
        AppDestination.DASHBOARD -> "Dashboard"
        AppDestination.SHORT_URLS -> "Short URLs"
        AppDestination.INSTANCE_SETTINGS -> "Instanzeinstellungen"
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text("LinkPilot", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Deine Shlink-Verwaltung",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                HorizontalDivider()
                NavigationDrawerItem(
                    label = { Text("Instanz-Manager") },
                    selected = destination == AppDestination.INSTANCE_MANAGER,
                    onClick = {
                        destination = AppDestination.INSTANCE_MANAGER
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )
                NavigationDrawerItem(
                    label = { Text("Einstellungen") },
                    selected = destination == AppDestination.SETTINGS,
                    onClick = {
                        destination = AppDestination.SETTINGS
                        scope.launch { drawerState.close() }
                    },
                    modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                )

                if (activeProfile != null) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Column(
                        modifier = Modifier.padding(horizontal = 28.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            "AKTIVE INSTANZ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(activeProfile.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            activeProfile.serverUrl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    NavigationDrawerItem(
                        label = { Text("Dashboard") },
                        selected = destination == AppDestination.DASHBOARD,
                        onClick = {
                            destination = AppDestination.DASHBOARD
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                    NavigationDrawerItem(
                        label = { Text("Short URLs") },
                        selected = destination == AppDestination.SHORT_URLS,
                        onClick = {
                            destination = AppDestination.SHORT_URLS
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                    NavigationDrawerItem(
                        label = { Text("Instanzeinstellungen") },
                        selected = destination == AppDestination.INSTANCE_SETTINGS,
                        onClick = {
                            destination = AppDestination.INSTANCE_SETTINGS
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
                    )
                }
            }
        },
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(title) },
                    navigationIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Text("☰", style = MaterialTheme.typography.titleLarge)
                        }
                    },
                )
            },
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                when (destination) {
                    AppDestination.INSTANCE_MANAGER -> ConnectionProfilesContent(connectionViewModel)
                    AppDestination.SETTINGS -> SettingsScreen()
                    AppDestination.DASHBOARD -> DashboardScreen(activeProfile)
                    AppDestination.SHORT_URLS -> ShortUrlsScreen(shortUrlsViewModel)
                    AppDestination.INSTANCE_SETTINGS -> ConnectionProfilesContent(connectionViewModel)
                }
            }
        }
    }
}

@Composable
private fun DashboardScreen(profile: ConnectionProfile?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Deine Links. Deine Kontrolle.", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Verwalte deine selbst gehosteten Shlink-Instanzen an einem Ort.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (profile != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text("Aktive Instanz", style = MaterialTheme.typography.labelLarge)
                    Text(profile.name, style = MaterialTheme.typography.titleLarge)
                    Text(profile.serverUrl, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}
