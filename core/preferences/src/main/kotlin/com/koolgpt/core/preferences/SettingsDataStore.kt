package com.koolgpt.core.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.ThemeMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "koolgpt_settings")

@Singleton
class SettingsDataStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private object Keys {
        val DEFAULT_MODEL_ID = stringPreferencesKey("default_model_id")
        val TEMPERATURE = floatPreferencesKey("temperature")
        val TOP_P = floatPreferencesKey("top_p")
        val TOP_K = intPreferencesKey("top_k")
        val REPEAT_PENALTY = floatPreferencesKey("repeat_penalty")
        val MAX_TOKENS = intPreferencesKey("max_tokens")
        val CONTEXT_SIZE = intPreferencesKey("context_size")
        val THREAD_COUNT = intPreferencesKey("thread_count")
        val GPU_LAYERS = intPreferencesKey("gpu_layers")
        val BACKEND = stringPreferencesKey("selected_backend")
        val SYSTEM_PROMPT = stringPreferencesKey("system_prompt")
        val THEME_MODE = stringPreferencesKey("theme_mode")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        val defaults = AppSettings()
        AppSettings(
            defaultModelId = prefs[Keys.DEFAULT_MODEL_ID] ?: defaults.defaultModelId,
            temperature = prefs[Keys.TEMPERATURE] ?: defaults.temperature,
            topP = prefs[Keys.TOP_P] ?: defaults.topP,
            topK = prefs[Keys.TOP_K] ?: defaults.topK,
            repeatPenalty = prefs[Keys.REPEAT_PENALTY] ?: defaults.repeatPenalty,
            maxTokens = prefs[Keys.MAX_TOKENS] ?: defaults.maxTokens,
            contextSize = prefs[Keys.CONTEXT_SIZE] ?: defaults.contextSize,
            threadCount = prefs[Keys.THREAD_COUNT] ?: defaults.threadCount,
            gpuLayers = prefs[Keys.GPU_LAYERS] ?: defaults.gpuLayers,
            selectedBackend = prefs[Keys.BACKEND]?.let { name ->
                InferenceBackend.entries.firstOrNull { it.name == name }
            } ?: defaults.selectedBackend,
            systemPrompt = prefs[Keys.SYSTEM_PROMPT] ?: defaults.systemPrompt,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: defaults.themeMode
        )
    }

    suspend fun getSnapshot(): AppSettings = settingsFlow.first()

    suspend fun update(transform: (AppSettings) -> AppSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = mapPrefs(prefs)
            val updated = transform(current)
            if (updated.defaultModelId != null) {
                prefs[Keys.DEFAULT_MODEL_ID] = updated.defaultModelId!!
            } else {
                prefs.remove(Keys.DEFAULT_MODEL_ID)
            }
            prefs[Keys.TEMPERATURE] = updated.temperature
            prefs[Keys.TOP_P] = updated.topP
            prefs[Keys.TOP_K] = updated.topK
            prefs[Keys.REPEAT_PENALTY] = updated.repeatPenalty
            prefs[Keys.MAX_TOKENS] = updated.maxTokens
            prefs[Keys.CONTEXT_SIZE] = updated.contextSize
            prefs[Keys.THREAD_COUNT] = updated.threadCount
            prefs[Keys.GPU_LAYERS] = updated.gpuLayers
            prefs[Keys.BACKEND] = updated.selectedBackend.name
            prefs[Keys.SYSTEM_PROMPT] = updated.systemPrompt
            prefs[Keys.THEME_MODE] = updated.themeMode.name
        }
    }

    suspend fun reset() {
        context.settingsDataStore.edit { it.clear() }
    }

    private fun mapPrefs(prefs: Preferences): AppSettings {
        val defaults = AppSettings()
        return AppSettings(
            defaultModelId = prefs[Keys.DEFAULT_MODEL_ID] ?: defaults.defaultModelId,
            temperature = prefs[Keys.TEMPERATURE] ?: defaults.temperature,
            topP = prefs[Keys.TOP_P] ?: defaults.topP,
            topK = prefs[Keys.TOP_K] ?: defaults.topK,
            repeatPenalty = prefs[Keys.REPEAT_PENALTY] ?: defaults.repeatPenalty,
            maxTokens = prefs[Keys.MAX_TOKENS] ?: defaults.maxTokens,
            contextSize = prefs[Keys.CONTEXT_SIZE] ?: defaults.contextSize,
            threadCount = prefs[Keys.THREAD_COUNT] ?: defaults.threadCount,
            gpuLayers = prefs[Keys.GPU_LAYERS] ?: defaults.gpuLayers,
            selectedBackend = prefs[Keys.BACKEND]?.let { name ->
                InferenceBackend.entries.firstOrNull { it.name == name }
            } ?: defaults.selectedBackend,
            systemPrompt = prefs[Keys.SYSTEM_PROMPT] ?: defaults.systemPrompt,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                ThemeMode.entries.firstOrNull { it.name == name }
            } ?: defaults.themeMode
        )
    }
}
