package com.koolgpt.presentation.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.AiModel
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.usecase.DownloadModelUseCase
import com.koolgpt.domain.usecase.LoadModelUseCase
import com.koolgpt.domain.usecase.UnloadModelUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ModelsUiState(
    val models: List<AiModel> = emptyList(),
    val loadState: ModelLoadState = ModelLoadState.Unloaded,
    val totalStorageMb: Long = 0L,
    val errorMessage: String? = null
)

@HiltViewModel
class ModelsViewModel @Inject constructor(
    private val modelRepository: ModelRepository,
    private val inferenceEngine: InferenceEngine,
    private val downloadModelUseCase: DownloadModelUseCase,
    private val loadModelUseCase: LoadModelUseCase,
    private val unloadModelUseCase: UnloadModelUseCase
) : ViewModel() {

    private val errorMessage = MutableStateFlow<String?>(null)

    val uiState: StateFlow<ModelsUiState> = combine(
        modelRepository.observeModels(),
        inferenceEngine.loadState,
        errorMessage
    ) { models, loadState, error ->
        val usedBytes = models.filter { it.isDownloaded }.sumOf { it.sizeBytes }
        ModelsUiState(
            models = models,
            loadState = loadState,
            totalStorageMb = usedBytes / (1024L * 1024L),
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ModelsUiState()
    )

    fun downloadModel(modelId: String) {
        viewModelScope.launch {
            downloadModelUseCase(modelId)
        }
    }

    fun pauseDownload(modelId: String) {
        viewModelScope.launch {
            modelRepository.pauseDownload(modelId)
        }
    }

    fun cancelDownload(modelId: String) {
        viewModelScope.launch {
            modelRepository.cancelDownload(modelId)
        }
    }

    fun deleteModel(modelId: String) {
        viewModelScope.launch {
            modelRepository.deleteModelFiles(modelId)
        }
    }

    fun setDefaultAndLoad(modelId: String) {
        viewModelScope.launch {
            modelRepository.setDefaultModel(modelId)
            loadModelUseCase(modelId).onFailure { err ->
                errorMessage.value = err.message ?: "Failed to load model."
            }
        }
    }

    fun unloadModel() {
        viewModelScope.launch {
            unloadModelUseCase()
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }
}
