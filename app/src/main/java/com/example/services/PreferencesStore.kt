package com.example.services

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "sehat_prefs")

class PreferencesStore(private val context: Context) {
    private val keyDarkMode = booleanPreferencesKey("dark_mode")
    private val keyLanguage = stringPreferencesKey("language")

    val darkModeFlow: Flow<Boolean> = context.dataStore.data.map { it[keyDarkMode] ?: false }
    val languageFlow: Flow<String> = context.dataStore.data.map { it[keyLanguage] ?: "hinglish" }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit { it[keyDarkMode] = enabled }
    }

    suspend fun setLanguage(langCode: String) {
        context.dataStore.edit { it[keyLanguage] = langCode }
    }
}
