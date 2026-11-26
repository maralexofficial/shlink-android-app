package xyz.maralex.linkpilot.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LinkPilotDarkColors = darkColorScheme(
    primary = Color(0xFF13B989),
    onPrimary = Color(0xFF06251D),
    primaryContainer = Color(0xFF0B2B2E),
    onPrimaryContainer = Color(0xFFA6F4D8),
    secondary = Color(0xFF9BAABD),
    onSecondary = Color(0xFF15202D),
    secondaryContainer = Color(0xFF1C2B3D),
    onSecondaryContainer = Color(0xFFDCE5EF),
    tertiary = Color(0xFF79D7C0),
    onTertiary = Color(0xFF08251F),
    background = Color(0xFF0C1321),
    onBackground = Color(0xFFF2F5F8),
    surface = Color(0xFF0B0E18),
    onSurface = Color(0xFFF2F5F8),
    surfaceVariant = Color(0xFF151E2C),
    onSurfaceVariant = Color(0xFFADB8C6),
    outline = Color(0xFF39485A),
    outlineVariant = Color(0xFF29384A),
    error = Color(0xFFFF7777),
    onError = Color(0xFF3B0909),
    scrim = Color(0xB3000000),
)

@Composable
fun LinkPilotTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    MaterialTheme(colorScheme = LinkPilotDarkColors) {
        Surface(
            color = LinkPilotDarkColors.background,
            content = content,
        )
    }
}
