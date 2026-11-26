package xyz.maralex.linkpilot.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LinkPilotDarkColors = darkColorScheme(
    primary = Color(0xFF14B98A),
    onPrimary = Color(0xFF06251D),
    primaryContainer = Color(0xFF0D3A35),
    onPrimaryContainer = Color(0xFFB7F5E2),
    secondary = Color(0xFF91A4B8),
    onSecondary = Color(0xFF101B2A),
    secondaryContainer = Color(0xFF1B2B3D),
    onSecondaryContainer = Color(0xFFDCE7F2),
    tertiary = Color(0xFF70D9B8),
    onTertiary = Color(0xFF08251F),
    background = Color(0xFF080F19),
    onBackground = Color(0xFFF3F7FB),
    surface = Color(0xFF101C2A),
    onSurface = Color(0xFFF3F7FB),
    surfaceVariant = Color(0xFF172638),
    onSurfaceVariant = Color(0xFFAAB8C8),
    surfaceTint = Color(0xFF14B98A),
    outline = Color(0xFF34495F),
    outlineVariant = Color(0xFF26384B),
    error = Color(0xFFFF7777),
    onError = Color(0xFF3B0909),
    scrim = Color(0xCC02070D),
)

@Composable
fun LinkPilotTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = LinkPilotDarkColors) {
        Surface(color = LinkPilotDarkColors.background, content = content)
    }
}
