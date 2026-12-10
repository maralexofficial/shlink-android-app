package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.material3.rememberDrawerState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import xyz.maralex.linkpilot.AppLanguage
import xyz.maralex.linkpilot.BuildConfig
import xyz.maralex.linkpilot.FontSize
import xyz.maralex.linkpilot.LocaleStrings
import xyz.maralex.linkpilot.ShortUrlDisplaySettings
import xyz.maralex.linkpilot.ShortUrlLayout
import xyz.maralex.linkpilot.ThemeMode
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.shorturl.ShortUrl

// Merged shell (Phases 1 + 2 + 3 + 4). Merge notes:
// - Phase 1: sealed AppDestination with ShortUrlDetail, titleFor(), pendingEdit
//   handoff from the detail screen back to the list's editor dialog.
// - Phase 2: the single SnackbarHostState, the feedbackEvents collector, and
//   the global dismissible AlertBanner above the content. The shell owns the
//   feedback display: showFeedback() is the one lambda passed down to
//   SettingsScreen, ShortUrlsScreen and ShortUrlDetailScreen, so no
//   onFeedback parameter needs threading through LinkPilotApp/MainActivity.
// - Phase 3: fontSize / onFontSizeChange are forwarded to SettingsScreen.
// - Phases 3/4: the detail route wires the real copy/share/QR handlers
//   (clipboard, share sheet, locally generated QR bitmap) into the detail
//   screen's slots. Delete feedback is NOT emitted by the detail screen:
//   ShortUrlsViewModel.delete() emits feedback.shortUrlDeleted through
//   feedbackEvents after a successful delete (Phase 2).
// - QR save (1.1.0): the detail route also wires onSaveQr — it re-encodes
//   the same short URL as a PNG (same 512 size as the displayed bitmap)
//   and writes it to the gallery via MediaStore, with success/failure
//   feedback through showFeedback.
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
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    var navigationState by remember(activeProfile?.id) {
        mutableStateOf(AppNavigationState.root(hasActiveProfile = activeProfile != null))
    }
    val destination = navigationState.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    // Phase 2: one snackbar host for the whole shell. ViewModel feedback
    // events and per-screen confirmations are both shown here, never per screen.
    val snackbarHostState = remember { SnackbarHostState() }
    // Phase 1: list state is read here so the detail route can resolve its
    // item from the current page, and the pending edit request from the
    // detail screen can be handed to the list screen.
    val shortUrlsState by shortUrlsViewModel.state.collectAsState()
    var pendingEdit by remember { mutableStateOf<ShortUrl?>(null) }
    // Phase 2: the banner is dismissed per error code: a new error re-shows
    // it, while the same error stays dismissed until the state changes.
    var dismissedError by remember { mutableStateOf<String?>(null) }

    // Phase 2: the one place feedback becomes a visible snackbar.
    // An update notice carries an action that opens the release page.
    fun showFeedback(feedback: AppFeedback) {
        scope.launch {
            when (feedback) {
                is AppFeedback.UpdateAvailable -> {
                    val result = snackbarHostState.showSnackbar(
                        message = feedback.resolve(strings),
                        actionLabel = strings["feedback.updateView"],
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        runCatching { uriHandler.openUri(feedback.releaseUrl) }
                    }
                }
                else -> snackbarHostState.showSnackbar(feedback.resolve(strings))
            }
        }
    }

    // Declared before the LaunchedEffect blocks below: a local function
    // cannot be called before its declaration, and the share-intent effect
    // navigates to the new detail screen (that forward reference broke
    // :app:compileDebugKotlin and :app:compileReleaseKotlin in CI).
    fun navigate(target: AppDestination) {
        if (navigationState.current != target) {
            navigationState = navigationState.navigate(target)
        }
        scope.launch { drawerState.close() }
    }

    LaunchedEffect(Unit) {
        shortUrlsViewModel.feedbackEvents.collect { feedback ->
            snackbarHostState.showSnackbar(feedback.resolve(strings))
        }
    }

    // Share intent: after a shared URL was shortened, open its detail
    // screen (QR, copy, share). The flag is cleared once the navigation
    // happened so going back does not re-open it.
    LaunchedEffect(shortUrlsState.shareCreated) {
        val created = shortUrlsState.shareCreated
        if (created != null) {
            navigate(AppDestination.ShortUrlDetail(created.shortCode, created.domain))
            shortUrlsViewModel.consumeShareCreated()
        }
    }

    // Update check: exactly once per app start (guarded by UpdateCheckOnce,
    // so re-entering this shell does not re-check). Silent on any failure —
    // no network, a still-private repo (404) or a bad payload simply means
    // no notice; the check never surfaces an error.
    LaunchedEffect(Unit) {
        if (UpdateCheckOnce.tryMarkChecked()) {
            val result = UpdateChecker(currentVersion = BuildConfig.VERSION_NAME).check()
            if (result is UpdateCheckResult.Available) {
                showFeedback(AppFeedback.UpdateAvailable(result.version.toString(), result.releaseUrl))
            }
        }
    }

    LinkPilotBackHandler(
        drawerState = drawerState,
        canNavigateBack = navigationState.canGoBack,
        onNavigateBack = { navigationState = navigationState.pop() },
    )
    // Phase 1: was a mapOf(AppDestination to title); a map cannot key a
    // ShortUrlDetail data class, so titles are resolved with a when().
    fun titleFor(destination: AppDestination): String = when (destination) {
        AppDestination.DASHBOARD -> strings["navigation.dashboard"]
        AppDestination.SHORT_URLS -> strings["navigation.shortUrls"]
        AppDestination.DOMAINS -> strings["navigation.domains"]
        AppDestination.TAGS -> strings["navigation.tags"]
        AppDestination.INSTANCE_MANAGER -> strings["navigation.instanceManager"]
        AppDestination.INSTANCE_SETTINGS -> strings["navigation.instanceSettings"]
        AppDestination.SETTINGS -> strings["navigation.settings"]
        is AppDestination.ShortUrlDetail -> strings["short_urls.detailTitle"]
    }

    AppNavigationDrawer(
        drawerState = drawerState,
        activeProfile = activeProfile,
        destination = destination,
        onNavigate = ::navigate,
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(1.dp)) {
                            Text(titleFor(destination), style = MaterialTheme.typography.titleLarge)
                            // Phase 1: the detail screen also shows the
                            // profile name, like the other profile screens.
                            if (activeProfile != null && (destination is AppDestination.ShortUrlDetail || destination in listOf(
                                    AppDestination.DASHBOARD,
                                    AppDestination.SHORT_URLS,
                                    AppDestination.DOMAINS,
                                    AppDestination.TAGS,
                                    AppDestination.INSTANCE_SETTINGS,
                                ))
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
                // Phase 2: global alert banner slot, above the content and
                // below the TopAppBar. Shows the current ShortUrls error
                // (mapped to a locale key); the inline error Card inside
                // ShortUrlsScreen stays the retry location and is NOT removed.
                val errorMessageKey = shortUrlErrorMessageKey(shortUrlsState.error)
                if (errorMessageKey != null && dismissedError != shortUrlsState.error) {
                    AlertBanner(
                        message = strings[errorMessageKey],
                        kind = AlertKind.ERROR,
                        onDismiss = { dismissedError = shortUrlsState.error },
                    )
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    when (destination) {
                        AppDestination.DASHBOARD -> {
                            // Weekly top links load once per profile (the
                            // ViewModel caches the result); entering the
                            // dashboard again reuses it.
                            LaunchedEffect(activeProfile?.id) {
                                shortUrlsViewModel.loadWeeklyTopLinks()
                            }
                            DashboardScreen(
                                activeProfile,
                                weeklyTopLinks = shortUrlsState.weeklyTopLinks,
                                onNavigate = ::navigate,
                                onOpenTopLink = { link ->
                                    navigate(AppDestination.ShortUrlDetail(link.shortCode, link.domain))
                                },
                                onRetryTopLinks = { shortUrlsViewModel.loadWeeklyTopLinks(force = true) },
                            )
                        }
                        AppDestination.SHORT_URLS -> ShortUrlsScreen(
                            viewModel = shortUrlsViewModel,
                            displaySettings = shortUrlDisplaySettings,
                            onOpenDetail = { item ->
                                navigate(AppDestination.ShortUrlDetail(item.shortCode, item.domain))
                            },
                            editRequest = pendingEdit,
                            onEditRequestConsumed = { pendingEdit = null },
                            onCopyShortUrl = { url ->
                                copyToClipboard(context, url, "short-url")
                                showFeedback(AppFeedback.Message("feedback.copiedShortUrl"))
                            },
                        )
                        // Phase 1: the detail screen resolves its item from
                        // the list state. Phases 3/4 wire the real copy,
                        // share and QR handlers into its slots here.
                        is AppDestination.ShortUrlDetail -> {
                            // Visit history loads lazily when the detail
                            // opens; results are cached per link, and the
                            // detail section reports failures itself.
                            LaunchedEffect(destination.shortCode, destination.domain) {
                                shortUrlsViewModel.loadVisits(destination.shortCode, destination.domain)
                            }
                            val item = shortUrlsState.items.firstOrNull {
                                it.shortCode == destination.shortCode && it.domain == destination.domain
                            }
                            if (item != null) {
                                val qrBitmap = remember(item.shortUrl) {
                                    QrCodeGenerator.generate(item.shortUrl)
                                }
                                ShortUrlDetailScreen(
                                    shortUrl = item,
                                    onBack = { navigationState = navigationState.pop() },
                                    onEdit = { edited ->
                                        pendingEdit = edited
                                        navigationState = navigationState.pop()
                                    },
                                    onDelete = { deleted ->
                                        shortUrlsViewModel.delete(deleted)
                                        navigationState = navigationState.pop()
                                    },
                                    onCopyShortUrl = { url ->
                                        copyToClipboard(context, url, "short-url")
                                        showFeedback(AppFeedback.Message("feedback.copiedShortUrl"))
                                    },
                                    onCopyLongUrl = { url ->
                                        copyToClipboard(context, url, "long-url")
                                        showFeedback(AppFeedback.Message("feedback.copiedLongUrl"))
                                    },
                                    onShare = { url ->
                                        shareShortUrl(context, url)
                                        showFeedback(AppFeedback.Message("feedback.sharedShortUrl"))
                                    },
                                    onSaveQr = {
                                        scope.launch {
                                            val saved = withContext(Dispatchers.IO) {
                                                val matrix = QrCodeGenerator.encodeMatrix(item.shortUrl, 512)
                                                val png = matrix?.let { QrCodePng.encode(it) }
                                                png != null && saveQrCodeToGallery(
                                                    context,
                                                    png,
                                                    QrCodePng.fileName(item.shortCode),
                                                )
                                            }
                                            showFeedback(
                                                AppFeedback.Message(
                                                    if (saved) "feedback.qrCodeSaved" else "feedback.qrCodeSaveFailed",
                                                    isError = !saved,
                                                ),
                                            )
                                        }
                                    },
                                    qrBitmap = qrBitmap,
                                    visitsState = shortUrlsState.visits,
                                    onRetryVisits = { shortUrlsViewModel.retryVisits() },
                                )
                            } else {
                                ShortUrlDetailNotFound(
                                    onBack = { navigationState = navigationState.pop() },
                                )
                            }
                        }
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
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            appLanguage = appLanguage,
                            onAppLanguageChange = onAppLanguageChange,
                            fontSize = fontSize,
                            onFontSizeChange = onFontSizeChange,
                            shortUrlDisplaySettings = shortUrlDisplaySettings,
                            onShortUrlLayoutChange = onShortUrlLayoutChange,
                            onShortUrlPreviewsChange = onShortUrlPreviewsChange,
                            onShortUrlItemsPerPageChange = onShortUrlItemsPerPageChange,
                            strings = localeStrings,
                            onFeedback = ::showFeedback,
                        )
                    }
                }
            }
        }
    }
}
