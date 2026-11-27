package xyz.maralex.linkpilot

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.linkPilotPreferences by preferencesDataStore(name = "linkpilot_preferences")

class AppPreferences(context: Context) {
    private val store = context.applicationContext.linkPilotPreferences

    val themeMode: Flow<ThemeMode> = store.data.map { preferences ->
        ThemeMode.fromStorage(preferences[THEME_MODE])
    }

    val appLanguage: Flow<AppLanguage> = store.data.map { preferences ->
        AppLanguage.fromStorage(preferences[APP_LANGUAGE])
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        store.edit { preferences -> preferences[APP_LANGUAGE] = language.storageValue }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { preferences -> preferences[THEME_MODE] = mode.storageValue }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
    }
}
