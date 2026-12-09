package xyz.maralex.linkpilot

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.linkPilotPreferences by preferencesDataStore(name = "linkpilot_preferences")

enum class ShortUrlLayout(val storageValue: String) {
    CARDS("cards"),
    LIST("list");

    companion object {
        fun fromStorage(value: String?): ShortUrlLayout =
            entries.firstOrNull { it.storageValue == value } ?: CARDS
    }
}

data class ShortUrlDisplaySettings(
    val layout: ShortUrlLayout = ShortUrlLayout.CARDS,
    val previewsEnabled: Boolean = true,
    val itemsPerPage: Int = 20,
) {
    companion object {
        val PAGE_SIZES = listOf(10, 20, 50, 100)
        fun normalizePageSize(value: Int?): Int = value?.takeIf { it in PAGE_SIZES } ?: 20
    }
}

class AppPreferences(context: Context) {
    private val store = context.applicationContext.linkPilotPreferences

    val themeMode: Flow<ThemeMode> = store.data.map { preferences ->
        ThemeMode.fromStorage(preferences[THEME_MODE])
    }

    val appLanguage: Flow<AppLanguage> = store.data.map { preferences ->
        AppLanguage.fromStorage(preferences[APP_LANGUAGE])
    }

    val fontSize: Flow<FontSize> = store.data.map { preferences ->
        FontSize.fromStorage(preferences[FONT_SIZE])
    }

    val shortUrlDisplaySettings: Flow<ShortUrlDisplaySettings> = store.data.map { preferences ->
        ShortUrlDisplaySettings(
            layout = ShortUrlLayout.fromStorage(preferences[SHORT_URL_LAYOUT]),
            previewsEnabled = preferences[SHORT_URL_PREVIEWS] ?: true,
            itemsPerPage = ShortUrlDisplaySettings.normalizePageSize(preferences[SHORT_URL_PAGE_SIZE]),
        )
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        store.edit { preferences -> preferences[APP_LANGUAGE] = language.storageValue }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { preferences -> preferences[THEME_MODE] = mode.storageValue }
    }

    suspend fun setFontSize(value: FontSize) {
        store.edit { preferences -> preferences[FONT_SIZE] = value.storageValue }
    }

    suspend fun setShortUrlLayout(layout: ShortUrlLayout) {
        store.edit { preferences -> preferences[SHORT_URL_LAYOUT] = layout.storageValue }
    }

    suspend fun setShortUrlPreviewsEnabled(enabled: Boolean) {
        store.edit { preferences -> preferences[SHORT_URL_PREVIEWS] = enabled }
    }

    suspend fun setShortUrlItemsPerPage(items: Int) {
        store.edit { preferences ->
            preferences[SHORT_URL_PAGE_SIZE] = ShortUrlDisplaySettings.normalizePageSize(items)
        }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FONT_SIZE = stringPreferencesKey("font_size")
        val SHORT_URL_LAYOUT = stringPreferencesKey("short_url_layout")
        val SHORT_URL_PREVIEWS = booleanPreferencesKey("short_url_previews_enabled")
        val SHORT_URL_PAGE_SIZE = intPreferencesKey("short_url_items_per_page")
    }
}
