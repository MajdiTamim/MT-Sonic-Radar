package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "mt_sonic_radar_prefs")

class SettingsRepository(private val context: Context) {
    private object Keys {
        val SPIRIT_THEME = stringPreferencesKey("spirit_theme")
        val APP_ICON_STYLE = stringPreferencesKey("app_icon_style")
        val LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REFRESH_RATE_MODE = stringPreferencesKey("refresh_rate_mode")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs ->
            UserSettings(
                spiritTheme = SpiritTheme.fromId(prefs[Keys.SPIRIT_THEME]),
                appIconStyle = AppIconStyle.fromId(prefs[Keys.APP_ICON_STYLE]),
                language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
                themeMode = ThemeMode.fromId(prefs[Keys.THEME_MODE]),
                refreshRateMode = RefreshRateMode.fromId(prefs[Keys.REFRESH_RATE_MODE])
            )
        }

    suspend fun setSpiritTheme(theme: SpiritTheme) {
        context.dataStore.edit { it[Keys.SPIRIT_THEME] = theme.id }
    }

    suspend fun setAppIconStyle(style: AppIconStyle) {
        context.dataStore.edit { it[Keys.APP_ICON_STYLE] = style.id }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setRefreshRateMode(mode: RefreshRateMode) {
        context.dataStore.edit { it[Keys.REFRESH_RATE_MODE] = mode.id }
    }
}
