package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumiDataStore by preferencesDataStore(name = "lumi_preferences")

data class LocalAppearancePrefs(
    val globalThemeId: String = "ocean_blue",
    val darkMode: Boolean = true,
    val appLanguage: String = "en",
    val translationLanguage: String = "en"
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_ID = stringPreferencesKey("global_theme_id")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val APP_LANG = stringPreferencesKey("app_language")
        val TRANS_LANG = stringPreferencesKey("translation_language")
    }

    val appearanceFlow: Flow<LocalAppearancePrefs> = context.lumiDataStore.data.map { prefs ->
        LocalAppearancePrefs(
            globalThemeId = prefs[Keys.THEME_ID] ?: "ocean_blue",
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            appLanguage = prefs[Keys.APP_LANG] ?: "en",
            translationLanguage = prefs[Keys.TRANS_LANG] ?: "en"
        )
    }

    suspend fun saveAppearance(
        globalThemeId: String,
        darkMode: Boolean,
        appLanguage: String,
        translationLanguage: String
    ) {
        context.lumiDataStore.edit { prefs ->
            prefs[Keys.THEME_ID] = globalThemeId
            prefs[Keys.DARK_MODE] = darkMode
            prefs[Keys.APP_LANG] = appLanguage
            prefs[Keys.TRANS_LANG] = translationLanguage
        }
    }
}
