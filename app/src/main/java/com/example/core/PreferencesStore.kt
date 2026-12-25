package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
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
    private val updateRepoKey = stringPreferencesKey("update_repo_full_name")
    private val autoCheckUpdatesKey = booleanPreferencesKey("auto_check_updates")
    private val autoPushOnSaveKey = booleanPreferencesKey("auto_push_on_save")
    private val lastCheckedMsKey = stringPreferencesKey("update_last_checked_ms")
    private val hasBlazePlanKey = booleanPreferencesKey("has_blaze_plan")
    private val tokenSaverEnabledKey = booleanPreferencesKey("token_saver_enabled")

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

    val updateRepoFullName: Flow<String> = context.studioDataStore.data.map { prefs ->
        prefs[updateRepoKey].orEmpty()
    }

    val autoCheckUpdates: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[autoCheckUpdatesKey] ?: true
    }

    val autoPushOnSave: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[autoPushOnSaveKey] ?: false
    }

    val lastCheckedMs: Flow<Long> = context.studioDataStore.data.map { prefs ->
        prefs[lastCheckedMsKey]?.toLongOrNull() ?: 0L
    }

    val hasBlazePlan: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[hasBlazePlanKey] ?: false
    }

    val tokenSaverEnabled: Flow<Boolean> = context.studioDataStore.data.map { prefs ->
        prefs[tokenSaverEnabledKey] ?: true
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.studioDataStore.edit { prefs -> prefs[themeKey] = mode.name }
    }

    suspend fun setDefaultModelId(modelId: String) {
        context.studioDataStore.edit { prefs -> prefs[defaultModelKey] = modelId }
    }

    suspend fun setUpdateRepoFullName(fullName: String) {
        context.studioDataStore.edit { prefs -> prefs[updateRepoKey] = fullName.trim() }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.studioDataStore.edit { prefs -> prefs[autoCheckUpdatesKey] = enabled }
    }

    suspend fun setAutoPushOnSave(enabled: Boolean) {
        context.studioDataStore.edit { prefs -> prefs[autoPushOnSaveKey] = enabled }
    }

    suspend fun setLastCheckedMs(epochMs: Long) {
        context.studioDataStore.edit { prefs -> prefs[lastCheckedMsKey] = epochMs.toString() }
    }

    suspend fun setHasBlazePlan(enabled: Boolean) {
        context.studioDataStore.edit { prefs -> prefs[hasBlazePlanKey] = enabled }
    }

    suspend fun setTokenSaverEnabled(enabled: Boolean) {
        context.studioDataStore.edit { prefs -> prefs[tokenSaverEnabledKey] = enabled }
    }
}
