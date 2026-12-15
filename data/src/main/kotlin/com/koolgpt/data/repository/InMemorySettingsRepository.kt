package com.koolgpt.data.repository

import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.ThemeMode
import com.koolgpt.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemorySettingsRepository @Inject constructor() : SettingsRepository {

    private val settings = MutableStateFlow(AppSettings())

    override fun observeSettings(): Flow<AppSettings> = settings.asStateFlow()

    override suspend fun getSettings(): AppSettings = settings.value

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settings.update(transform)
    }

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        settings.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun updateSystemPrompt(prompt: String) {
        settings.update { it.copy(systemPrompt = prompt) }
    }

    override suspend fun updateBackend(backend: InferenceBackend) {
        settings.update { it.copy(selectedBackend = backend) }
    }

    override suspend fun resetToDefaults() {
        settings.value = AppSettings()
    }
}
