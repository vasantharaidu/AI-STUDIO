package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.GeminiModelSpec
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studioDataStore by preferencesDataStore(name = "studio_mobile_prefs")

class PreferencesStore(private val context: Context) {
    private val themeKey = stringPreferencesKey("theme_mode")
    private val defaultModelKey = stringPreferencesKey("default_model_id")

    val themeMode: Flow<ThemeMode> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[themeKey]
        enumValues<ThemeMode>().firstOrNull { it.name == raw } ?: ThemeMode.DARK
    }

    val defaultModelId: Flow<String> = context.studioDataStore.data.map { prefs ->
        val raw = prefs[defaultModelKey]
        if (raw != null && GeminiModelSpec.AVAILABLE_MODELS.any { it.modelId == raw }) {
            raw
        } else {
            GeminiModelSpec.DEFAULT.modelId
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.studioDataStore.edit { prefs ->
            prefs[themeKey] = mode.name
        }
    }

    suspend fun setDefaultModelId(modelId: String) {
        context.studioDataStore.edit { prefs ->
            prefs[defaultModelKey] = modelId
        }
    }
}
