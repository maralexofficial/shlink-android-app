package xyz.maralex.linkpilot

enum class AppLanguage(val storageValue: String, val localeTag: String) {
    SYSTEM("system", ""),
    GERMAN("de", "de"),
    ENGLISH("en", "en");

    fun resolve(systemLanguageTag: String): String = when (this) {
        SYSTEM -> if (systemLanguageTag.startsWith("en", ignoreCase = true)) "en" else "de"
        GERMAN -> "de"
        ENGLISH -> "en"
    }

    companion object {
        fun fromStorage(value: String?): AppLanguage =
            entries.firstOrNull { it.storageValue == value } ?: SYSTEM
    }
}
