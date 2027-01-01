package com.example.core

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.lumeraDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumera_settings")

class SettingsStore(private val context: Context) {
    private object Keys {
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val PREFERRED_MODEL = stringPreferencesKey("preferred_model")
        val AUTO_READ_ALOUD = booleanPreferencesKey("auto_read_aloud")
    }

    val settingsFlow: Flow<AppSettings> = context.lumeraDataStore.data.map { prefs ->
        val isDark = prefs[Keys.DARK_MODE] ?: true
        val langName = prefs[Keys.LANGUAGE] ?: AppLanguage.AUTO.name
        val modelName = prefs[Keys.PREFERRED_MODEL] ?: AiModelOption.GEMINI_4_HYDROGEN.name
        val autoRead = prefs[Keys.AUTO_READ_ALOUD] ?: false
        AppSettings(
            isDarkMode = isDark,
            language = runCatching { AppLanguage.valueOf(langName) }.getOrDefault(AppLanguage.AUTO),
            preferredModel = runCatching { AiModelOption.valueOf(modelName) }.getOrDefault(AiModelOption.GEMINI_4_HYDROGEN),
            autoReadAloud = autoRead,
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.lumeraDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.lumeraDataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setPreferredModel(model: AiModelOption) {
        context.lumeraDataStore.edit { it[Keys.PREFERRED_MODEL] = model.name }
    }

    suspend fun setAutoReadAloud(enabled: Boolean) {
        context.lumeraDataStore.edit { it[Keys.AUTO_READ_ALOUD] = enabled }
    }
}
