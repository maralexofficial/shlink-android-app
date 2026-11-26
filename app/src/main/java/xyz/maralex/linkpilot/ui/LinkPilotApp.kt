package xyz.maralex.linkpilot.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import xyz.maralex.linkpilot.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkPilotApp(
    connectionViewModel: ConnectionProfilesViewModel,
    shortUrlsViewModel: ShortUrlsViewModel,
) {
    var selectedTab by remember { mutableStateOf(0) }
    Scaffold(
        topBar = {
            Column {
                Text(
                    stringResource(R.string.app_name),
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleLarge,
                )
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = {
                        Text(stringResource(R.string.connections_section_title))
                    })
                    Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = {
                        Text(stringResource(R.string.short_urls_title))
                    })
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            if (selectedTab == 0) {
                ConnectionProfilesContent(connectionViewModel)
            } else {
                ShortUrlsScreen(shortUrlsViewModel)
            }
        }
    }
}
