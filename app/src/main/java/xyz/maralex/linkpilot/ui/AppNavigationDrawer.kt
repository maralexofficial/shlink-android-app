package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.LocalLocaleStrings
import xyz.maralex.linkpilot.domain.connection.ConnectionProfile

@Composable
internal fun AppNavigationDrawer(
    drawerState: DrawerState,
    activeProfile: ConnectionProfile?,
    destination: AppDestination,
    onNavigate: (AppDestination) -> Unit,
    content: @Composable () -> Unit,
) {
    val strings = LocalLocaleStrings.current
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
                    Text(strings["navigation.subtitle"], style = MaterialTheme.typography.titleLarge)
                    Text(strings["navigation.tagline"], style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DrawerSectionLabel(strings["navigation.appSection"])
                DrawerItem(strings["navigation.instanceManager"], destination == AppDestination.INSTANCE_MANAGER) { onNavigate(AppDestination.INSTANCE_MANAGER) }
                DrawerItem(strings["navigation.settings"], destination == AppDestination.SETTINGS) { onNavigate(AppDestination.SETTINGS) }
                if (activeProfile != null) {
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(strings["dashboard.activeInstance"], style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        Text(activeProfile.name, style = MaterialTheme.typography.titleMedium)
                        Text(activeProfile.serverUrl, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                    }
                    DrawerSectionLabel(strings["navigation.managementSection"])
                    DrawerItem(strings["navigation.dashboard"], destination == AppDestination.DASHBOARD) { onNavigate(AppDestination.DASHBOARD) }
                    DrawerItem(strings["navigation.shortUrls"], destination == AppDestination.SHORT_URLS) { onNavigate(AppDestination.SHORT_URLS) }
                    DrawerItem(strings["navigation.domains"], destination == AppDestination.DOMAINS) { onNavigate(AppDestination.DOMAINS) }
                    DrawerItem(strings["navigation.tags"], destination == AppDestination.TAGS) { onNavigate(AppDestination.TAGS) }
                    DrawerItem(strings["navigation.instanceSettings"], destination == AppDestination.INSTANCE_SETTINGS) { onNavigate(AppDestination.INSTANCE_SETTINGS) }
                }
                Spacer(Modifier.weight(1f))
                Text(strings["navigation.drawerFooter"], Modifier.padding(24.dp), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        content = content,
    )
}
