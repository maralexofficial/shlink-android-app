package xyz.maralex.linkpilot.core.designsystem

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import xyz.maralex.linkpilot.FontSize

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

/**
 * The STANDARD base typography: stock Material 3 weights, with a few sizes
 * reduced so the app reads slightly more compact than stock Material 3.
 * Everything else (display styles, titleMedium/titleSmall, bodyMedium/bodySmall,
 * all label styles) keeps the stock Material 3 size.
 *
 * Reduced sizes (STANDARD): headlineLarge 32sp -> 28sp, headlineMedium 28sp -> 24sp,
 * headlineSmall 24sp -> 20sp, titleLarge 22sp -> 18sp, bodyLarge 16sp -> 15sp.
 */
private val LinkPilotTypography = Typography().let { defaults ->
    defaults.copy(
        headlineLarge = defaults.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 28.sp),
        headlineMedium = defaults.headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 24.sp),
        headlineSmall = defaults.headlineSmall.copy(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        titleLarge = defaults.titleLarge.copy(fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
        titleMedium = defaults.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = defaults.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = defaults.bodyLarge.copy(fontSize = 15.sp),
        labelLarge = defaults.labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}

/** Upper bound for the scaled headlineLarge size (LARGE must not exceed stock 32sp). */
private val MaxHeadlineLarge = 32.sp

/**
 * Pure font-size scaling. [TextUnit.Unspecified] is passed through untouched so
 * styles without an explicit size are never turned into a broken 0sp/NaN value.
 * Kept separate from [scaledTypography] so the math stays unit-testable on the JVM
 * without constructing a [Typography].
 */
fun scaleFontSize(base: TextUnit, factor: Float): TextUnit {
    if (base == TextUnit.Unspecified) return base
    return (base.value * factor).sp
}

private fun TextStyle.scaled(factor: Float): TextStyle =
    copy(fontSize = scaleFontSize(fontSize, factor))

/**
 * Returns the app typography for [fontSize]: the STANDARD base sizes above,
 * multiplied by the size's scale factor (COMPACT 0.88, STANDARD 1.0, LARGE 1.12).
 * Only `fontSize` is scaled; weights, line heights and letter spacing are kept
 * from the base typography. headlineLarge is capped at 32sp.
 */
fun scaledTypography(fontSize: FontSize): Typography {
    val factor = fontSize.scaleFactor
    return LinkPilotTypography.let { base ->
        base.copy(
            displayLarge = base.displayLarge.scaled(factor),
            displayMedium = base.displayMedium.scaled(factor),
            displaySmall = base.displaySmall.scaled(factor),
            headlineLarge = base.headlineLarge.copy(
                // TextUnit is not Comparable, so cap on the raw sp value.
                fontSize = minOf(
                    scaleFontSize(base.headlineLarge.fontSize, factor).value,
                    MaxHeadlineLarge.value,
                ).sp,
            ),
            headlineMedium = base.headlineMedium.scaled(factor),
            headlineSmall = base.headlineSmall.scaled(factor),
            titleLarge = base.titleLarge.scaled(factor),
            titleMedium = base.titleMedium.scaled(factor),
            titleSmall = base.titleSmall.scaled(factor),
            bodyLarge = base.bodyLarge.scaled(factor),
            bodyMedium = base.bodyMedium.scaled(factor),
            bodySmall = base.bodySmall.scaled(factor),
            labelLarge = base.labelLarge.scaled(factor),
            labelMedium = base.labelMedium.scaled(factor),
            labelSmall = base.labelSmall.scaled(factor),
        )
    }
}

@Composable
fun LinkPilotTheme(
    darkTheme: Boolean = true,
    fontSize: FontSize = FontSize.STANDARD,
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) LinkPilotDarkColors else LinkPilotLightColors
    val typography = remember(fontSize) { scaledTypography(fontSize) }
    MaterialTheme(
        colorScheme = colors,
        typography = typography,
        shapes = LinkPilotShapes,
    ) {
        Surface(color = colors.background, content = content)
    }
}
