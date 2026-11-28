package xyz.maralex.linkpilot.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * LinkPilot's dark palette is deliberately navy-first.
 * Teal is reserved for interactive and semantic accents; it must not tint surfaces.
 */
private val LinkPilotDarkColors = darkColorScheme(
    primary = Color(0xFF18C99A), onPrimary = Color(0xFF05251D),
    primaryContainer = Color(0xFF103D39), onPrimaryContainer = Color(0xFFC0F8E8),
    secondary = Color(0xFF9DB2C9), onSecondary = Color(0xFF0C1A2B),
    secondaryContainer = Color(0xFF1A3048), onSecondaryContainer = Color(0xFFE0EBF7),
    tertiary = Color(0xFF77DFC0), onTertiary = Color(0xFF08251F),
    background = Color(0xFF050C18), onBackground = Color(0xFFF3F7FC),
    surface = Color(0xFF0B1728), onSurface = Color(0xFFF3F7FC),
    surfaceVariant = Color(0xFF11243A), onSurfaceVariant = Color(0xFFC0CDDC),
    surfaceTint = Color(0xFF0B1728), outline = Color(0xFF49617B),
    outlineVariant = Color(0xFF293F58), error = Color(0xFFFF8585),
    onError = Color(0xFF3B0909), scrim = Color(0xD9000611),
)

private val LinkPilotLightColors = lightColorScheme(
    primary = Color(0xFF087F62), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB7F5E2), onPrimaryContainer = Color(0xFF06251D),
    secondary = Color(0xFF526579), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE7F2), onSecondaryContainer = Color(0xFF101B2A),
    tertiary = Color(0xFF087F62), onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF4F7FA), onBackground = Color(0xFF101B2A),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF101B2A),
    surfaceVariant = Color(0xFFE8EEF3), onSurfaceVariant = Color(0xFF526579),
    surfaceTint = Color(0xFFFFFFFF), outline = Color(0xFF8293A3),
    outlineVariant = Color(0xFFD2DCE5), error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF), scrim = Color(0x66000000),
)

private val LinkPilotShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val LinkPilotTypography = Typography().let { defaults ->
    defaults.copy(
        headlineLarge = defaults.headlineLarge.copy(fontWeight = FontWeight.Bold),
        headlineMedium = defaults.headlineMedium.copy(fontWeight = FontWeight.Bold),
        headlineSmall = defaults.headlineSmall.copy(fontWeight = FontWeight.Bold),
        titleLarge = defaults.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = defaults.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = defaults.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        labelLarge = defaults.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

@Composable
fun LinkPilotTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) LinkPilotDarkColors else LinkPilotLightColors
    MaterialTheme(
        colorScheme = colors,
        typography = LinkPilotTypography,
        shapes = LinkPilotShapes,
    ) {
        Surface(color = colors.background, content = content)
    }
}
