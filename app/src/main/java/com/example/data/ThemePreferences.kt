package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.uiPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "bumen_ui_prefs")

/**
 * Local DataStore preferences for Dark/Light theme, notifications toggle, and language selection.
 */
class ThemePreferences(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode_enabled")
    private val orderNotifKey = booleanPreferencesKey("order_notifications_enabled")
    private val promoNotifKey = booleanPreferencesKey("promo_notifications_enabled")
    private val languageKey = stringPreferencesKey("app_language_code")

    val isDarkTheme: Flow<Boolean> = context.uiPrefsDataStore.data.map { prefs ->
        prefs[darkModeKey] ?: false
    }

    val orderNotificationsEnabled: Flow<Boolean> = context.uiPrefsDataStore.data.map { prefs ->
        prefs[orderNotifKey] ?: true
    }

    val promoNotificationsEnabled: Flow<Boolean> = context.uiPrefsDataStore.data.map { prefs ->
        prefs[promoNotifKey] ?: true
    }

    val languageCode: Flow<String> = context.uiPrefsDataStore.data.map { prefs ->
        prefs[languageKey] ?: "id"
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.uiPrefsDataStore.edit { prefs -> prefs[darkModeKey] = enabled }
    }

    suspend fun setOrderNotifications(enabled: Boolean) {
        context.uiPrefsDataStore.edit { prefs -> prefs[orderNotifKey] = enabled }
    }

    suspend fun setPromoNotifications(enabled: Boolean) {
        context.uiPrefsDataStore.edit { prefs -> prefs[promoNotifKey] = enabled }
    }

    suspend fun setLanguageCode(code: String) {
        val safe = if (code == "en") "en" else "id"
        context.uiPrefsDataStore.edit { prefs -> prefs[languageKey] = safe }
    }
}
