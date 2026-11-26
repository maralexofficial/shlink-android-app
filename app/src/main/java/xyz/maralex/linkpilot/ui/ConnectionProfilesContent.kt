package xyz.maralex.linkpilot.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.R
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile
import xyz.maralex.linkpilot.domain.connection.ConnectionTestResult

@Composable
fun ConnectionProfilesContent(viewModel: ConnectionProfilesViewModel) {
    val state by viewModel.state.collectAsState()
    var name by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("https://") }
    var apiKey by remember { mutableStateOf("") }
    var showEditor by remember { mutableStateOf(false) }
    var saveRequested by remember { mutableStateOf(false) }
    var observedSaving by remember { mutableStateOf(false) }
    var profilePendingDelete by remember { mutableStateOf<ConnectionProfile?>(null) }

    LaunchedEffect(state.editingProfileId, state.profiles) {
        val profile = state.profiles.firstOrNull { it.id == state.editingProfileId }
        if (profile != null) {
            name = profile.name
            serverUrl = profile.serverUrl
            apiKey = ""
        } else if (state.editingProfileId == null && !showEditor) {
            name = ""
            serverUrl = "https://"
            apiKey = ""
        }
    }
    LaunchedEffect(state.saving) {
        if (state.saving) observedSaving = true
        else if (observedSaving && saveRequested && state.saveCompleted) {
            showEditor = false
            saveRequested = false
            observedSaving = false
        } else if (!state.saving) observedSaving = false
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 300.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Deine Links. Deine Kontrolle.", style = MaterialTheme.typography.headlineMedium)
                Text("Verwalte deine selbst gehosteten Shlink-Instanzen an einem Ort.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val addInstance: () -> Unit = {
                        viewModel.cancelEdit()
                        name = ""
                        serverUrl = "https://"
                        apiKey = ""
                        showEditor = true
                    }
                    if (maxWidth < 420.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Deine Instanzen", style = MaterialTheme.typography.titleLarge)
                                Text("${state.profiles.size} gespeicherte Profile", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = addInstance, modifier = Modifier.fillMaxWidth()) { Text("Instanz hinzufügen") }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("Deine Instanzen", style = MaterialTheme.typography.titleLarge)
                                Text("${state.profiles.size} gespeicherte Profile", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = addInstance) { Text("Instanz hinzufügen") }
                        }
                    }
                }
            }
        }
        if (state.isLoading) item(span = { GridItemSpan(maxLineSpan) }) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Instanzen werden geladen", style = MaterialTheme.typography.titleMedium)
                            Text("Gespeicherte Verbindungsprofile werden eingelesen.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        if (state.error) item(span = { GridItemSpan(maxLineSpan) }) {
            Card(
                Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Eine Aktion ist fehlgeschlagen", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text("Die Instanzdaten konnten nicht aktualisiert werden oder die Aktion wurde abgelehnt. Prüfe deine Verbindung und versuche es erneut.", color = MaterialTheme.colorScheme.onErrorContainer)
                    OutlinedButton(onClick = { viewModel.refresh() }) { Text("Instanzen erneut laden") }
                }
            }
        }
        if (state.profiles.isEmpty() && !state.isLoading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Noch keine Instanz eingerichtet", style = MaterialTheme.typography.titleMedium)
                        Text("Füge deine erste Shlink-Instanz hinzu. Du kannst mehrere Profile speichern – auch für denselben Server.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { showEditor = true }) { Text("Erste Instanz hinzufügen") }
                    }
                }
            }
        }
        items(state.profiles, key = ConnectionProfile::id) { profile ->
            InstanceProfileCard(
                profile = profile,
                active = profile.id == state.activeProfileId,
                testing = state.testingProfileId == profile.id,
                testResult = state.testResults[profile.id],
                onActivate = { viewModel.setActive(profile.id) },
                onTest = { viewModel.testProfile(profile.id) },
                onEdit = { viewModel.editProfile(profile); showEditor = true },
                onDelete = { profilePendingDelete = profile },
            )
        }
    }

    if (showEditor) {
        AlertDialog(
            onDismissRequest = {
                if (!state.saving) {
                    showEditor = false
                    saveRequested = false
                    viewModel.cancelEdit()
                }
            },
            title = { Text(if (state.editingProfileId == null) "Shlink-Instanz hinzufügen" else "Instanz bearbeiten") },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.profile_name_label)) }, singleLine = true, enabled = !state.saving)
                    OutlinedTextField(serverUrl, { serverUrl = it }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.server_url_label)) }, placeholder = { Text("https://shlink.example.com") }, singleLine = true, enabled = !state.saving)
                    OutlinedTextField(
                        apiKey, { apiKey = it }, Modifier.fillMaxWidth(),
                        label = { Text(if (state.editingProfileId == null) stringResource(R.string.api_key_label) else stringResource(R.string.api_key_optional_label)) },
                        visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !state.saving,
                    )
                    if (state.error) Text(stringResource(R.string.profile_save_error), color = MaterialTheme.colorScheme.error)
                    state.draftTestResult?.let { result -> StatusBanner(connectionResultText(result), success = result == ConnectionTestResult.Connected) }
                    Text("Der API-Key wird lokal geschützt gespeichert und nicht in der Oberfläche angezeigt.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = { saveRequested = true; viewModel.saveProfile(name, serverUrl, apiKey) },
                    enabled = !state.saving && name.isNotBlank() && serverUrl.startsWith("https://", true) && (state.editingProfileId != null || apiKey.isNotBlank()),
                ) {
                    if (state.saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(if (state.editingProfileId == null) "Prüfen & speichern" else "Verbindung prüfen & übernehmen")
                }
            },
            dismissButton = {
                SecondaryActionButton(onClick = { showEditor = false; saveRequested = false; viewModel.cancelEdit() }, enabled = !state.saving) {
                    Text(stringResource(R.string.cancel_edit))
                }
            },
        )
    }

    profilePendingDelete?.let { profile ->
        AlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text(stringResource(R.string.delete_profile)) },
            text = { Text(stringResource(R.string.confirm_delete_profile, profile.name)) },
            confirmButton = { DestructiveActionButton(onClick = { viewModel.deleteProfile(profile.id); profilePendingDelete = null }) { Text(stringResource(R.string.delete_profile)) } },
            dismissButton = { SecondaryActionButton(onClick = { profilePendingDelete = null }) { Text(stringResource(R.string.cancel_edit)) } },
        )
    }
}

@Composable
private fun InstanceProfileCard(
    profile: ConnectionProfile,
    active: Boolean,
    testing: Boolean,
    testResult: ConnectionTestResult?,
    onActivate: () -> Unit,
    onTest: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                if (active) Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                    Text("AKTIV", Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(profile.serverUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            testResult?.let {
                StatusBanner(connectionResultText(it), success = it == ConnectionTestResult.Connected)
            }
            if (testing) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.connection_testing), style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (!active) SecondaryActionButton(onClick = onActivate) { Text(stringResource(R.string.set_active_profile)) }
                SecondaryActionButton(onClick = onTest, enabled = !testing) { Text(stringResource(R.string.test_connection)) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                SecondaryActionButton(onClick = onEdit) { Text(stringResource(R.string.edit_profile)) }
                DestructiveActionButton(onClick = onDelete) { Text(stringResource(R.string.delete_profile)) }
            }
        }
    }
}

@Composable
internal fun connectionResultText(result: ConnectionTestResult): String = when (result) {
    ConnectionTestResult.Connected -> stringResource(R.string.connection_connected)
    ConnectionTestResult.Unauthorized -> stringResource(R.string.connection_unauthorized)
    ConnectionTestResult.CredentialUnavailable -> stringResource(R.string.connection_credential_unavailable)
    ConnectionTestResult.Forbidden -> stringResource(R.string.connection_forbidden)
    ConnectionTestResult.Unreachable -> stringResource(R.string.connection_unreachable)
    ConnectionTestResult.NetworkError -> stringResource(R.string.connection_network_error)
    ConnectionTestResult.DnsError -> stringResource(R.string.connection_dns_error)
    ConnectionTestResult.TlsError -> stringResource(R.string.connection_tls_error)
    ConnectionTestResult.Timeout -> stringResource(R.string.connection_timeout)
    is ConnectionTestResult.ApiError -> stringResource(R.string.connection_api_error, result.status)
}
