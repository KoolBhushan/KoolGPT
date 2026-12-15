package com.koolgpt.data.repository

import com.koolgpt.core.preferences.SettingsDataStore
import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.ThemeMode
import com.koolgpt.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    private val settingsDataStore: SettingsDataStore
) : SettingsRepository {

    override fun observeSettings(): Flow<AppSettings> = settingsDataStore.settingsFlow

    override suspend fun getSettings(): AppSettings = settingsDataStore.getSnapshot()

    override suspend fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsDataStore.update(transform)
    }

    override suspend fun updateThemeMode(themeMode: ThemeMode) {
        settingsDataStore.update { it.copy(themeMode = themeMode) }
    }

    override suspend fun updateSystemPrompt(prompt: String) {
        settingsDataStore.update { it.copy(systemPrompt = prompt) }
    }

    override suspend fun updateBackend(backend: InferenceBackend) {
        settingsDataStore.update { it.copy(selectedBackend = backend) }
    }

    override suspend fun resetToDefaults() {
        settingsDataStore.reset()
    }
}
