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
    val translationLanguage: String = "en",
    val stunServerUrl: String = "stun:stun.l.google.com:19302",
    val turnServerUrl: String = "",
    val webrtcEnabled: Boolean = true,
    val backgroundAlertsEnabled: Boolean = true
)

class PreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_ID = stringPreferencesKey("global_theme_id")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val APP_LANG = stringPreferencesKey("app_language")
        val TRANS_LANG = stringPreferencesKey("translation_language")
        val STUN_URL = stringPreferencesKey("stun_server_url")
        val TURN_URL = stringPreferencesKey("turn_server_url")
        val WEBRTC_ENABLED = booleanPreferencesKey("webrtc_enabled")
        val BG_ALERTS_ENABLED = booleanPreferencesKey("background_alerts_enabled")
    }

    val appearanceFlow: Flow<LocalAppearancePrefs> = context.lumiDataStore.data.map { prefs ->
        LocalAppearancePrefs(
            globalThemeId = prefs[Keys.THEME_ID] ?: "ocean_blue",
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            appLanguage = prefs[Keys.APP_LANG] ?: "en",
            translationLanguage = prefs[Keys.TRANS_LANG] ?: "en",
            stunServerUrl = prefs[Keys.STUN_URL] ?: "stun:stun.l.google.com:19302",
            turnServerUrl = prefs[Keys.TURN_URL] ?: "",
            webrtcEnabled = prefs[Keys.WEBRTC_ENABLED] ?: true,
            backgroundAlertsEnabled = prefs[Keys.BG_ALERTS_ENABLED] ?: true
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

    suspend fun saveCallingConfig(
        stunServerUrl: String,
        turnServerUrl: String,
        webrtcEnabled: Boolean
    ) {
        context.lumiDataStore.edit { prefs ->
            prefs[Keys.STUN_URL] = stunServerUrl.trim().ifBlank { "stun:stun.l.google.com:19302" }
            prefs[Keys.TURN_URL] = turnServerUrl.trim()
            prefs[Keys.WEBRTC_ENABLED] = webrtcEnabled
        }
    }

    suspend fun saveBackgroundAlerts(enabled: Boolean) {
        context.lumiDataStore.edit { prefs ->
            prefs[Keys.BG_ALERTS_ENABLED] = enabled
        }
    }
}
