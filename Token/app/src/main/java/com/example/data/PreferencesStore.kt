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

private val Context.smartTokenDataStore: DataStore<Preferences> by preferencesDataStore(name = "smarttoken_prefs")

data class LocalPreferences(
    val language: String = "en",
    val darkMode: Boolean = false,
    val elderlyMode: Boolean = false,
)

class PreferencesStore(private val context: Context) {
    private val keyLang = stringPreferencesKey("language")
    private val keyDark = booleanPreferencesKey("dark_mode")
    private val keyElderly = booleanPreferencesKey("elderly_mode")

    val preferences: Flow<LocalPreferences> = context.smartTokenDataStore.data.map { prefs ->
        LocalPreferences(
            language = prefs[keyLang] ?: "en",
            darkMode = prefs[keyDark] ?: false,
            elderlyMode = prefs[keyElderly] ?: false,
        )
    }

    suspend fun setLanguage(lang: String) {
        context.smartTokenDataStore.edit { it[keyLang] = if (lang == "hi") "hi" else "en" }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.smartTokenDataStore.edit { it[keyDark] = enabled }
    }

    suspend fun setElderlyMode(enabled: Boolean) {
        context.smartTokenDataStore.edit { it[keyElderly] = enabled }
    }
}
