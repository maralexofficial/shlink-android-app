package xyz.maralex.linkpilot

import android.content.res.AssetManager
import org.json.JSONObject
import androidx.compose.runtime.staticCompositionLocalOf

val LocalLocaleStrings = staticCompositionLocalOf<LocaleStrings> { error("LocaleStrings not provided") }

class LocaleStrings private constructor(private val values: Map<String, String>) {
    operator fun get(key: String): String = values[key] ?: key

    companion object {
        private val catalogFiles = listOf(
            "common.json",
            "navigation.json",
            "settings.json",
            "dashboard.json",
            "instances.json",
            "domains.json",
            "tags.json",
            "first_run.json",
            "short_urls.json",
            // Phase 2: feedback messages (snackbar confirmations and errors).
            "feedback.json",
            // Phase 4: QR code labels.
            "qr.json",
        )

        fun load(assets: AssetManager, language: String): LocaleStrings {
            val selectedLanguage = language.takeIf { it == "de" || it == "en" } ?: "de"
            val fallbackLanguage = if (selectedLanguage == "de") "en" else "de"
            val values = linkedMapOf<String, String>()

            fun loadCatalogs(catalogLanguage: String) {
                catalogFiles.forEach { file ->
                    val namespace = file.removeSuffix(".json")
                    val json = assets.open("locales/$catalogLanguage/$file").bufferedReader().use { it.readText() }
                    flatten(JSONObject(json), namespace, values)
                }
            }

            // Load fallback first; the selected language overwrites matching keys.
            loadCatalogs(fallbackLanguage)
            loadCatalogs(selectedLanguage)
            return LocaleStrings(values)
        }

        private fun flatten(json: JSONObject, prefix: String, output: MutableMap<String, String>) {
            val keys = json.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = json.get(key)
                val path = if (prefix.isEmpty()) key else "$prefix.$key"
                if (value is JSONObject) flatten(value, path, output)
                else output[path] = value.toString()
            }
        }
    }
}
