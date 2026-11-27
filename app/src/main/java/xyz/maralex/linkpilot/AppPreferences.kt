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

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { preferences -> preferences[THEME_MODE] = mode.storageValue }
    }

    private companion object {
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
