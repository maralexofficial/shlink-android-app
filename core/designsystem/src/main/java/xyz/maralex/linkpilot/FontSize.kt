package xyz.maralex.linkpilot

/**
 * User-selectable font size for the whole app.
 *
 * Lives in the designsystem module (not in the app module next to [ThemeMode]
 * and [AppLanguage]) on purpose: [xyz.maralex.linkpilot.core.designsystem.LinkPilotTheme]
 * and `scaledTypography` need this type, and the designsystem module cannot
 * depend on the app module (the dependency runs app -> designsystem).
 * The package stays `xyz.maralex.linkpilot`, so call sites in the app module
 * use it exactly as they use [ThemeMode] and [AppLanguage].
 *
 * The scale factor is applied to every text style's font size, on top of the
 * reduced STANDARD base sizes defined in LinkPilotTheme.kt.
 */
enum class FontSize(val storageValue: String, val scaleFactor: Float) {
    COMPACT("compact", 0.88f),
    STANDARD("standard", 1.0f),
    LARGE("large", 1.12f);

    companion object {
        fun fromStorage(value: String?): FontSize =
            entries.firstOrNull { it.storageValue == value } ?: STANDARD
    }
}
