package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.ThemeMode

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private enum class SettingsTab(val title: String) {
    APPEARANCE("Aussehen"),
    LANGUAGE("Sprache"),
    ABOUT("Über"),
}

@Composable
fun SettingsScreen(themeMode: ThemeMode, onThemeModeChange: (ThemeMode) -> Unit) {
    var selectedTab by remember { mutableStateOf(SettingsTab.APPEARANCE) }
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 600.dp
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("App-Einstellungen", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Diese Einstellungen gelten unabhängig davon, welche Shlink-Instanz gerade ausgewählt ist.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (wideLayout) {
                TabRow(selectedTabIndex = selectedTab.ordinal) {
                    SettingsTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = { Text(tab.title, maxLines = 1) },
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SettingsTab.entries.forEach { tab ->
                        val selected = selectedTab == tab
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedTab = tab },
                            color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                else MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.medium,
                            border = if (selected) null else androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 13.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                            ) {
                                Text(
                                    tab.title,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                )
                                if (selected) {
                                    Text(
                                        "AUSGEWÄHLT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (selectedTab) {
                SettingsTab.APPEARANCE -> AppearanceSettingsContent(themeMode, onThemeModeChange)
                SettingsTab.LANGUAGE -> LanguageSettingsContent()
                SettingsTab.ABOUT -> AboutSettingsContent()
            }
        }
    }
}

@Composable
private fun AppearanceSettingsContent(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
) {
    SettingsCard {
        Text("Erscheinungsbild", style = MaterialTheme.typography.titleLarge)
        Text(
            "Wähle, wie LinkPilot dargestellt werden soll.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf(
            ThemeMode.SYSTEM to "Systemstandard",
            ThemeMode.LIGHT to "Hell",
            ThemeMode.DARK to "Dunkel",
        ).forEach { (mode, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onThemeModeChange(mode) }
                    .padding(vertical = 5.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = themeMode == mode,
                    onClick = { onThemeModeChange(mode) },
                )
                Column(
                    modifier = Modifier.padding(start = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(label, style = MaterialTheme.typography.titleMedium)
                    if (mode == ThemeMode.SYSTEM) {
                        Text(
                            "Übernimmt die Darstellung deines Android-Geräts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageSettingsContent() {
    SettingsCard {
        Text("Sprache", style = MaterialTheme.typography.titleLarge)
        Text(
            "App-Sprache",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "Deutsch",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            "Die Sprachauswahl wird in einer späteren Ausbaustufe ergänzt.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutSettingsContent() {
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsCard {
            Text("Über Maralex", style = MaterialTheme.typography.titleLarge)
            Text(
                "Entwicklung, Projekte und Open-Source-Arbeit.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MaralexLink("Website", "www.maralex.xyz") { uriHandler.openUri("https://www.maralex.xyz") }
                MaralexLink("X", "x.com/maralexxyz") { uriHandler.openUri("https://x.com/maralexxyz") }
                MaralexLink("GitHub", "github.com/maralexofficial") { uriHandler.openUri("https://github.com/maralexofficial") }
            }
        }
        SettingsCard {
            Text("Über LinkPilot", style = MaterialTheme.typography.titleLarge)
            Text("Version 0.1.0", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Deine Shlink-Verwaltung.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
    }
}

@Composable
private fun MaralexLink(label: String, address: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(address, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
        Text("↗", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
    }
}
