package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.LocalLocaleStrings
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
import xyz.maralex.linkpilot.domain.connection.ConnectionProfileValidator

@Composable
fun ConnectionProfilesContent(viewModel: ConnectionProfilesViewModel) {
    val strings = LocalLocaleStrings.current
    val state by viewModel.state.collectAsState()
    var name by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("https://") }
    val apiKeyState = remember { SensitiveTextState() }
    val apiKey = apiKeyState.value
    var showEditor by remember { mutableStateOf(false) }
    var saveRequested by remember { mutableStateOf(false) }
    var observedSaving by remember { mutableStateOf(false) }
    var profilePendingDelete by remember { mutableStateOf<ConnectionProfile?>(null) }

    val closeEditor: () -> Unit = {
        apiKeyState.clear()
        name = ""
        serverUrl = "https://"
        showEditor = false
        saveRequested = false
        viewModel.cancelEdit()
    }

    LaunchedEffect(state.editingProfileId, state.profiles) {
        val profile = state.profiles.firstOrNull { it.id == state.editingProfileId }
        if (profile != null) {
            name = profile.name
            serverUrl = profile.serverUrl
            apiKeyState.clear()
        } else if (state.editingProfileId == null && !showEditor) {
            name = ""
            serverUrl = "https://"
            apiKeyState.clear()
        }
    }
    LaunchedEffect(state.saving) {
        if (state.saving) observedSaving = true
        else if (observedSaving && saveRequested && state.saveCompleted) {
            closeEditor()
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
                Text(strings["instances.heroTitle"], style = MaterialTheme.typography.headlineMedium)
                Text(strings["instances.heroIntro"], color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val addInstance: () -> Unit = {
                        viewModel.cancelEdit()
                        name = ""
                        serverUrl = "https://"
                        apiKeyState.clear()
                        showEditor = true
                    }
                    if (maxWidth < 420.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(strings["instances.heading"], style = MaterialTheme.typography.titleLarge)
                                Text("${state.profiles.size} ${strings["instances.profileCount"]}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = addInstance, modifier = Modifier.fillMaxWidth()) { Text(strings["instances.add"]) }
                        }
                    } else {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(strings["instances.heading"], style = MaterialTheme.typography.titleLarge)
                                Text("${state.profiles.size} ${strings["instances.profileCount"]}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Button(onClick = addInstance) { Text(strings["instances.add"]) }
                        }
                    }
                }
            }
        }
        if (state.isLoading) item(span = { GridItemSpan(maxLineSpan) }) {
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
                        Text(strings["instances.loading"], style = MaterialTheme.typography.titleMedium)
                        Text(strings["instances.loadingDescription"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    Text(strings["instances.failed"], style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                    Text(strings["instances.failedDescription"], color = MaterialTheme.colorScheme.onErrorContainer)
                    OutlinedButton(onClick = { viewModel.refresh() }) { Text(strings["instances.reload"]) }
                }
            }
        }
        if (state.profiles.isEmpty() && !state.isLoading) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings["instances.empty"], style = MaterialTheme.typography.titleMedium)
                        Text(strings["instances.emptyDescription"], color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Button(onClick = { showEditor = true }) { Text(strings["instances.addFirst"]) }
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
                onEdit = { apiKeyState.clear(); viewModel.editProfile(profile); showEditor = true },
                onDelete = { profilePendingDelete = profile },
            )
        }
    }

    if (showEditor) {
        LinkPilotAlertDialog(
            onDismissRequest = {
                if (!state.saving) {
                    closeEditor()
                }
            },
            title = { Text(if (state.editingProfileId == null) strings["instances.addTitle"] else strings["instances.editTitle"]) },
            text = {
                Column(Modifier.fillMaxWidth().heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text(strings["instances.profileName"]) }, singleLine = true, enabled = !state.saving)
                    OutlinedTextField(serverUrl, { serverUrl = it }, Modifier.fillMaxWidth(), label = { Text(strings["instances.serverUrl"]) }, placeholder = { Text(strings["instances.serverUrlHint"]) },
                        supportingText = {
                            if (serverUrl.trim().length > "https://".length && !ConnectionProfileValidator.isValidServerUrl(serverUrl)) {
                                Text(strings["first_run.serverDomainError"], color = MaterialTheme.colorScheme.error)
                            }
                        },
                        isError = serverUrl.trim().length > "https://".length && !ConnectionProfileValidator.isValidServerUrl(serverUrl),
                        singleLine = true, enabled = !state.saving)
                    OutlinedTextField(
                        apiKey, { apiKeyState.update(it) }, Modifier.fillMaxWidth(),
                        label = { Text(if (state.editingProfileId == null) strings["instances.apiKey"] else strings["instances.apiKeyOptional"]) },
                        visualTransformation = PasswordVisualTransformation(), singleLine = true, enabled = !state.saving,
                    )
                    if (state.error) Text(strings["instances.saveError"], color = MaterialTheme.colorScheme.error)
                    state.draftTestResult?.let { result -> StatusBanner(connectionResultText(result), success = result == ConnectionTestResult.Connected) }
                    Text(strings["instances.apiKeyHint"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton = {
                Button(
                    onClick = { saveRequested = true; viewModel.saveProfile(name, serverUrl, apiKey) },
                    enabled = !state.saving && name.isNotBlank() && ConnectionProfileValidator.isValidServerUrl(serverUrl) && (state.editingProfileId != null || apiKey.isNotBlank()),
                ) {
                    if (state.saving) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    else Text(if (state.editingProfileId == null) strings["instances.checkSave"] else strings["instances.checkApply"])
                }
            },
            dismissButton = {
                SecondaryActionButton(onClick = closeEditor, enabled = !state.saving) {
                    Text(strings["common.cancel"])
                }
            },
        )
    }

    profilePendingDelete?.let { profile ->
        LinkPilotAlertDialog(
            onDismissRequest = { profilePendingDelete = null },
            title = { Text(strings["instances.delete"]) },
            text = { Text(strings["instances.deleteConfirm"].replace("{name}", profile.name)) },
            confirmButton = { DestructiveActionButton(onClick = { viewModel.deleteProfile(profile.id); profilePendingDelete = null }) { Text(strings["instances.delete"]) } },
            dismissButton = { SecondaryActionButton(onClick = { profilePendingDelete = null }) { Text(strings["common.cancel"]) } },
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
    val strings = LocalLocaleStrings.current
    LinkPilotCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                if (active) Surface(color = MaterialTheme.colorScheme.primaryContainer, shape = MaterialTheme.shapes.small) {
                    Text(strings["instances.active"], Modifier.padding(horizontal = 10.dp, vertical = 5.dp), color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(profile.serverUrl, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            testResult?.let {
                StatusBanner(connectionResultText(it), success = it == ConnectionTestResult.Connected)
            }
            if (testing) Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(strings["instances.testing"], style = MaterialTheme.typography.bodySmall)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!active) SecondaryActionButton(onClick = onActivate) { Text(strings["instances.setActive"]) }
                SecondaryActionButton(onClick = onTest, enabled = !testing) { Text(strings["instances.test"]) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SecondaryActionButton(onClick = onEdit) { Text(strings["instances.edit"]) }
                DestructiveActionButton(onClick = onDelete) { Text(strings["instances.delete"]) }
            }
        }
    }
}

@Composable
internal fun connectionResultText(result: ConnectionTestResult): String {
    val strings = LocalLocaleStrings.current
    return when (result) {
        ConnectionTestResult.Connected -> strings["instances.resultConnected"]
        ConnectionTestResult.Unauthorized -> strings["instances.resultUnauthorized"]
        ConnectionTestResult.CredentialUnavailable -> strings["instances.resultCredentialUnavailable"]
        ConnectionTestResult.Forbidden -> strings["instances.resultForbidden"]
        ConnectionTestResult.Unreachable -> strings["instances.resultUnreachable"]
        ConnectionTestResult.NetworkError -> strings["instances.resultNetworkError"]
        ConnectionTestResult.DnsError -> strings["instances.resultDnsError"]
        ConnectionTestResult.TlsError -> strings["instances.resultTlsError"]
        ConnectionTestResult.Timeout -> strings["instances.resultTimeout"]
        is ConnectionTestResult.ApiError -> strings["instances.resultApiError"].replace("{status}", result.status.toString())
    }
}
