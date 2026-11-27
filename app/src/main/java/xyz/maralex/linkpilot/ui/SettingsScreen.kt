package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.ThemeMode
import xyz.maralex.linkpilot.AppLanguage
import xyz.maralex.linkpilot.LocaleStrings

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

private enum class SettingsTab(val key: String) {
    APPEARANCE("settings.appearance.title"), LANGUAGE("settings.language.title"), ABOUT("settings.about.linkpilot")
}

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    appLanguage: AppLanguage,
    onAppLanguageChange: (AppLanguage) -> Unit,
    strings: LocaleStrings,
) {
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
                Text(strings["settings.title"], style = MaterialTheme.typography.headlineSmall)
                Text(
                    strings["settings.intro"],
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (wideLayout) {
                TabRow(selectedTabIndex = selectedTab.ordinal) {
                    SettingsTab.entries.forEach { tab ->
                        Tab(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            text = { Text(strings[tab.key], maxLines = 1) },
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
                                    strings[tab.key],
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                )
                                if (selected) {
                                    Text(
                                        strings["common.actions.selected"],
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
                SettingsTab.APPEARANCE -> AppearanceSettingsContent(themeMode, onThemeModeChange, strings)
                SettingsTab.LANGUAGE -> LanguageSettingsContent(appLanguage, onAppLanguageChange, strings)
                SettingsTab.ABOUT -> AboutSettingsContent(strings)
            }
        }
    }
}

@Composable
private fun AppearanceSettingsContent(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    strings: LocaleStrings,
) {
    SettingsCard {
        Text(strings["settings.appearance.title"], style = MaterialTheme.typography.titleLarge)
        Text(
            strings["settings.appearance.description"],
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf(
            ThemeMode.SYSTEM to strings["settings.appearance.system"],
            ThemeMode.LIGHT to strings["settings.appearance.light"],
            ThemeMode.DARK to strings["settings.appearance.dark"],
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
                            strings["settings.appearance.systemHint"],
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
private fun LanguageSettingsContent(
    appLanguage: AppLanguage,
    onAppLanguageChange: (AppLanguage) -> Unit,
    strings: LocaleStrings,
) {
    SettingsCard {
        Text(strings["settings.language.title"], style = MaterialTheme.typography.titleLarge)
        Text(strings["settings.language.appLanguage"], style = MaterialTheme.typography.titleMedium)
        listOf(
            AppLanguage.SYSTEM to strings["common.language.system"],
            AppLanguage.GERMAN to strings["common.language.german"],
            AppLanguage.ENGLISH to strings["common.language.english"],
        ).forEach { (language, label) ->
            Row(
                modifier = Modifier.fillMaxWidth().clickable { onAppLanguageChange(language) }.padding(vertical = 5.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                RadioButton(selected = appLanguage == language, onClick = { onAppLanguageChange(language) })
                Text(label, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
        Text(strings["settings.language.description"], style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun AboutSettingsContent(strings: LocaleStrings) {
    val uriHandler = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        SettingsCard {
            Text(strings["settings.about.maralex"], style = MaterialTheme.typography.titleLarge)
            Text(
                strings["settings.about.maralexDescription"],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                MaralexLink(strings["settings.about.website"], "www.maralex.xyz") { uriHandler.openUri("https://www.maralex.xyz") }
                MaralexLink("X", "x.com/maralexxyz") { uriHandler.openUri("https://x.com/maralexxyz") }
                MaralexLink(strings["settings.about.github"], "github.com/maralexofficial") { uriHandler.openUri("https://github.com/maralexofficial") }
            }
        }
        SettingsCard {
            Text(strings["settings.about.linkpilot"], style = MaterialTheme.typography.titleLarge)
            Text(strings["settings.about.version"], color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                strings["settings.about.tagline"],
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
