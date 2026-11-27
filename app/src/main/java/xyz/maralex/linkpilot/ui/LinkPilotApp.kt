package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.coroutines.launch
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.ThemeMode
import xyz.maralex.linkpilot.AppLanguage
import xyz.maralex.linkpilot.LocaleStrings

@Composable
fun LinkPilotApp(
    connectionViewModel: ConnectionProfilesViewModel,
    shortUrlsViewModel: ShortUrlsViewModel,
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    localeStrings: LocaleStrings,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    val connectionState by connectionViewModel.state.collectAsState()
    val isOnline = rememberNetworkAvailability()
    when {
        connectionState.isLoading -> StartupStatusScreen(
            title = "LinkPilot wird gestartet",
            message = "Gespeicherte Shlink-Instanzen werden geladen.",
            loading = true,
            onRetry = {},
        )
        connectionState.error && connectionState.profiles.isEmpty() -> StartupStatusScreen(
            title = "Instanzen konnten nicht geladen werden",
            message = "Der lokale Profilspeicher ist momentan nicht erreichbar. Bitte versuche es erneut.",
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
            localeStrings = localeStrings,
            onAppLanguageChange = onAppLanguageChange,
            onThemeModeChange = onThemeModeChange,
        )
    }
}

@Composable
private fun StartupStatusScreen(
    title: String,
    message: String,
    loading: Boolean,
    onRetry: () -> Unit,
) {
    Box(Modifier.fillMaxSize().padding(28.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
            Column(
                Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (loading) CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                else Text("!", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.error)
                Text(title, style = MaterialTheme.typography.titleLarge)
                Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!loading) OutlinedButton(onClick = onRetry) { Text("Erneut versuchen") }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainNavigationShell(
    connectionViewModel: ConnectionProfilesViewModel,
    shortUrlsViewModel: ShortUrlsViewModel,
    isOnline: Boolean,
    onRetry: () -> Unit,
    activeProfile: ConnectionProfile?,
    themeMode: ThemeMode,
    appLanguage: AppLanguage,
    localeStrings: LocaleStrings,
    onAppLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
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
        AppDestination.DASHBOARD to "Dashboard",
        AppDestination.SHORT_URLS to "Short URLs",
        AppDestination.DOMAINS to "Domains",
        AppDestination.TAGS to "Tags",
        AppDestination.INSTANCE_MANAGER to "Instanz-Manager",
        AppDestination.INSTANCE_SETTINGS to "Instanzeinstellungen",
        AppDestination.SETTINGS to "Einstellungen",
    )
    fun navigate(target: AppDestination) {
        if (navigationState.current != target) {
            navigationState = navigationState.navigate(target)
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
            Column(Modifier.fillMaxSize().padding(padding)) {
                if (!isOnline) OfflineStatusBanner(onRetry = onRetry)
                Box(Modifier.weight(1f).fillMaxWidth()) {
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
                    AppDestination.SETTINGS -> SettingsScreen(themeMode, onThemeModeChange, appLanguage, onAppLanguageChange, localeStrings)
                }
                }
            }
        }
    }
}

@Composable
private fun DrawerSectionLabel(label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 20.dp, top = 18.dp, bottom = 8.dp)
            .heightIn(min = 28.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(16.dp)
                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.35.sp,
            ),
            color = MaterialTheme.colorScheme.primary,
        )
    }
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

@Composable
private fun OfflineStatusBanner(onRetry: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Keine Internetverbindung", style = MaterialTheme.typography.titleSmall)
                Text("API-Daten können derzeit nicht aktualisiert werden.", style = MaterialTheme.typography.bodySmall)
            }
            TextButton(onClick = onRetry) { Text("Erneut versuchen") }
        }
    }
}

@Composable
private fun rememberNetworkAvailability(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    fun isValidated(): Boolean = manager.activeNetwork?.let { network ->
        manager.getNetworkCapabilities(network)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
    } ?: false
    var online by remember(manager) { mutableStateOf(isValidated()) }
    DisposableEffect(manager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = isValidated() }
            override fun onLost(network: Network) { online = isValidated() }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) { online = isValidated() }
        }
        manager.registerDefaultNetworkCallback(callback)
        online = isValidated()
        onDispose { manager.unregisterNetworkCallback(callback) }
    }
    return online
}
