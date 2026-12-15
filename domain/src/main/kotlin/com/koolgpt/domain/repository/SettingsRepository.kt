package com.koolgpt.domain.repository

import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.ThemeMode
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    fun observeSettings(): Flow<AppSettings>
    suspend fun getSettings(): AppSettings
    suspend fun updateSettings(transform: (AppSettings) -> AppSettings)
    suspend fun updateThemeMode(themeMode: ThemeMode)
    suspend fun updateSystemPrompt(prompt: String)
    suspend fun updateBackend(backend: InferenceBackend)
    suspend fun resetToDefaults()
}
