package com.koolgpt.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.RuntimeDiagnostics
import com.koolgpt.domain.model.ThemeMode
import com.koolgpt.domain.repository.ConversationRepository
import com.koolgpt.domain.repository.SettingsRepository
import com.koolgpt.domain.usecase.UpdateModelSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val settings: AppSettings = AppSettings(),
    val diagnostics: RuntimeDiagnostics = RuntimeDiagnostics()
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val conversationRepository: ConversationRepository,
    private val updateModelSettingsUseCase: UpdateModelSettingsUseCase,
    inferenceEngine: InferenceEngine
) : ViewModel() {

    val uiState: StateFlow<SettingsUiState> = combine(
        settingsRepository.observeSettings(),
        inferenceEngine.diagnostics
    ) { settings, diagnostics ->
        SettingsUiState(
            settings = settings,
            diagnostics = diagnostics
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SettingsUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            settingsRepository.updateThemeMode(mode)
        }
    }

    fun setTemperature(value: Float) {
        viewModelScope.launch {
            updateModelSettingsUseCase { it.copy(temperature = value.coerceIn(0f, 2f)) }
        }
    }

    fun setThreadCount(threads: Int) {
        viewModelScope.launch {
            updateModelSettingsUseCase { it.copy(threadCount = threads.coerceIn(1, 8)) }
        }
    }

    fun setContextSize(size: Int) {
        viewModelScope.launch {
            updateModelSettingsUseCase { it.copy(contextSize = size.coerceIn(512, 8192)) }
        }
    }

    fun setGpuLayers(layers: Int) {
        viewModelScope.launch {
            updateModelSettingsUseCase { it.copy(gpuLayers = layers.coerceIn(0, 64)) }
        }
    }

    fun setSystemPrompt(prompt: String) {
        viewModelScope.launch {
            settingsRepository.updateSystemPrompt(prompt)
        }
    }

    fun setBackend(backend: InferenceBackend) {
        viewModelScope.launch {
            settingsRepository.updateBackend(backend)
        }
    }

    fun clearAllConversations() {
        viewModelScope.launch {
            conversationRepository.clearAllConversations()
        }
    }

    fun resetDefaults() {
        viewModelScope.launch {
            settingsRepository.resetToDefaults()
        }
    }
}
