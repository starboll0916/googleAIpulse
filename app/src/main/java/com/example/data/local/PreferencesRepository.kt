package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.AppLanguage
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.pulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "pulse_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("preferred_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val AUTO_TRANSLATE_KO = booleanPreferencesKey("auto_translate_ko")
        val LAST_REFRESH_MILLIS = longPreferencesKey("last_refresh_millis")
    }

    val preferencesFlow: Flow<UserPreferences> = context.pulseDataStore.data.map { prefs ->
        UserPreferences(
            preferredLanguage = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            autoTranslateKo = prefs[Keys.AUTO_TRANSLATE_KO] ?: true,
            lastRefreshMillis = prefs[Keys.LAST_REFRESH_MILLIS] ?: 0L
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.LANGUAGE] = language.code
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.key
        }
    }

    suspend fun setAutoTranslateKo(enabled: Boolean) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.AUTO_TRANSLATE_KO] = enabled
        }
    }

    suspend fun setLastRefreshMillis(timestamp: Long) {
        context.pulseDataStore.edit { prefs ->
            prefs[Keys.LAST_REFRESH_MILLIS] = timestamp
        }
    }
}
