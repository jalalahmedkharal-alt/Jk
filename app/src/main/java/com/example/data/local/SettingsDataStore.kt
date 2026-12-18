package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AiProvider
import com.example.model.AppSettings
import com.example.model.TitleLanguage
import com.example.model.TitleStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "titlespark_settings"
)

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val ACTIVE_PROVIDER = stringPreferencesKey("active_provider")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val OPENAI_API_KEY = stringPreferencesKey("openai_api_key")
        val OPENAI_MODEL = stringPreferencesKey("openai_model")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val SELECTED_LANGUAGE = stringPreferencesKey("selected_language")
        val SELECTED_STYLE = stringPreferencesKey("selected_style")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val provider = prefs[Keys.ACTIVE_PROVIDER]?.let { raw ->
            AiProvider.entries.firstOrNull { it.name == raw }
        } ?: AiProvider.GEMINI

        val language = prefs[Keys.SELECTED_LANGUAGE]?.let { raw ->
            TitleLanguage.entries.firstOrNull { it.name == raw }
        } ?: TitleLanguage.ENGLISH

        val style = prefs[Keys.SELECTED_STYLE]?.let { raw ->
            TitleStyle.entries.firstOrNull { it.name == raw }
        } ?: TitleStyle.VIRAL_CLICKBAIT

        AppSettings(
            activeProvider = provider,
            geminiApiKey = prefs[Keys.GEMINI_API_KEY].orEmpty(),
            geminiModel = prefs[Keys.GEMINI_MODEL].orEmpty().ifBlank { AiProvider.GEMINI.defaultModel },
            openAiApiKey = prefs[Keys.OPENAI_API_KEY].orEmpty(),
            openAiModel = prefs[Keys.OPENAI_MODEL].orEmpty().ifBlank { AiProvider.OPENAI.defaultModel },
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: false,
            selectedLanguage = language,
            selectedStyle = style
        )
    }

    suspend fun saveProviderSettings(
        activeProvider: AiProvider,
        geminiApiKey: String,
        geminiModel: String,
        openAiApiKey: String,
        openAiModel: String
    ) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PROVIDER] = activeProvider.name
            prefs[Keys.GEMINI_API_KEY] = geminiApiKey.trim()
            prefs[Keys.GEMINI_MODEL] = geminiModel.trim().ifBlank { AiProvider.GEMINI.defaultModel }
            prefs[Keys.OPENAI_API_KEY] = openAiApiKey.trim()
            prefs[Keys.OPENAI_MODEL] = openAiModel.trim().ifBlank { AiProvider.OPENAI.defaultModel }
        }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.IS_DARK_THEME] = isDark
        }
    }

    suspend fun setLanguage(language: TitleLanguage) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SELECTED_LANGUAGE] = language.name
        }
    }

    suspend fun setStyle(style: TitleStyle) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SELECTED_STYLE] = style.name
        }
    }
}
