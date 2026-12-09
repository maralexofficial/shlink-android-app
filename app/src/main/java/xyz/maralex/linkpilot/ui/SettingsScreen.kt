package xyz.maralex.linkpilot.ui

import xyz.maralex.linkpilot.ThemeMode
import xyz.maralex.linkpilot.AppLanguage
import xyz.maralex.linkpilot.FontSize
import xyz.maralex.linkpilot.LocaleStrings
import xyz.maralex.linkpilot.ShortUrlDisplaySettings
import xyz.maralex.linkpilot.ShortUrlLayout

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
    GENERAL("settings.general.title"), APPEARANCE("settings.appearance.title"), LANGUAGE("settings.language.title"), ABOUT("settings.about.linkpilot")
}

@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    appLanguage: AppLanguage,
    onAppLanguageChange: (AppLanguage) -> Unit,
    fontSize: FontSize,
    onFontSizeChange: (FontSize) -> Unit,
    shortUrlDisplaySettings: ShortUrlDisplaySettings,
    onShortUrlLayoutChange: (ShortUrlLayout) -> Unit,
    onShortUrlPreviewsChange: (Boolean) -> Unit,
    onShortUrlItemsPerPageChange: (Int) -> Unit,
    strings: LocaleStrings,
    // Phase 2 feedback channel (shared with Phase 2): emitted on font-size change;
    // the display host is owned by Phase 2. Default no-op until Phase 2 wires it.
    onFeedback: (AppFeedback) -> Unit = {},
) {
    var selectedTab by remember { mutableStateOf(SettingsTab.GENERAL) }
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
                SettingsTab.GENERAL -> GeneralSettingsContent(shortUrlDisplaySettings, onShortUrlLayoutChange, onShortUrlPreviewsChange, onShortUrlItemsPerPageChange, strings)
                // Merged (Phase 2 + Phase 3): theme/language changes emit a
                // snackbar confirmation via onFeedback, exactly like the
                // font-size change below does.
                SettingsTab.APPEARANCE -> AppearanceSettingsContent(
                    themeMode,
                    onThemeModeChange = { mode ->
                        onThemeModeChange(mode)
                        onFeedback(AppFeedback.Message("feedback.themeChanged"))
                    },
                    fontSize, onFontSizeChange, onFeedback, strings,
                )
                SettingsTab.LANGUAGE -> LanguageSettingsContent(
                    appLanguage,
                    onAppLanguageChange = { language ->
                        onAppLanguageChange(language)
                        onFeedback(AppFeedback.Message("feedback.languageChanged"))
                    },
                    strings,
                )
                SettingsTab.ABOUT -> AboutSettingsContent(strings)
            }
        }
    }
}

@Composable
private fun GeneralSettingsContent(
    settings: ShortUrlDisplaySettings,
    onLayoutChange: (ShortUrlLayout) -> Unit,
    onPreviewsChange: (Boolean) -> Unit,
    onItemsPerPageChange: (Int) -> Unit,
    strings: LocaleStrings,
) {
    SettingsCard {
        Text(strings["settings.general.title"], style = MaterialTheme.typography.titleLarge)
        Text(strings["settings.general.description"], color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(strings["settings.general.urlLayout"], style = MaterialTheme.typography.titleMedium)
        listOf(
            ShortUrlLayout.CARDS to strings["settings.general.cards"],
            ShortUrlLayout.LIST to strings["settings.general.list"],
        ).forEach { (layout, label) ->
            Row(
                Modifier.fillMaxWidth().clickable { onLayoutChange(layout) }.padding(vertical = 4.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                RadioButton(selected = settings.layout == layout, onClick = { onLayoutChange(layout) })
                Text(label, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            Modifier.fillMaxWidth().padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(strings["settings.general.previews"], style = MaterialTheme.typography.titleMedium)
                Text(strings["settings.general.previewsDescription"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = settings.previewsEnabled, onCheckedChange = onPreviewsChange, enabled = settings.layout == ShortUrlLayout.CARDS)
        }
        Text(
            if (settings.layout == ShortUrlLayout.LIST) strings["settings.general.previewsListHint"] else strings["settings.general.previewsHint"],
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(strings["settings.general.itemsPerPage"], style = MaterialTheme.typography.titleMedium)
        Text(strings["settings.general.itemsPerPageDescription"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShortUrlDisplaySettings.PAGE_SIZES.forEach { count ->
                FilterChip(
                    selected = settings.itemsPerPage == count,
                    onClick = { onItemsPerPageChange(count) },
                    label = { Text(count.toString()) },
                )
            }
        }
    }
}

@Composable
private fun AppearanceSettingsContent(
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    fontSize: FontSize,
    onFontSizeChange: (FontSize) -> Unit,
    onFeedback: (AppFeedback) -> Unit,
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
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Text(strings["settings.fontSize.title"], style = MaterialTheme.typography.titleMedium)
        Text(
            strings["settings.fontSize.description"],
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        listOf(
            FontSize.COMPACT to strings["settings.fontSize.compact"],
            FontSize.STANDARD to strings["settings.fontSize.standard"],
            FontSize.LARGE to strings["settings.fontSize.large"],
        ).forEach { (size, label) ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (size != fontSize) {
                            onFontSizeChange(size)
                            onFeedback(AppFeedback.Message("feedback.fontSizeChanged"))
                        }
                    }
                    .padding(vertical = 5.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                RadioButton(
                    selected = fontSize == size,
                    onClick = {
                        if (size != fontSize) {
                            onFontSizeChange(size)
                            onFeedback(AppFeedback.Message("feedback.fontSizeChanged"))
                        }
                    },
                )
                Text(label, modifier = Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleMedium)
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
    LinkPilotCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = 20.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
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
