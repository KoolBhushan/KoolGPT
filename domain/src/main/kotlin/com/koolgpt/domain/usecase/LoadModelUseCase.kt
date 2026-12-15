package com.koolgpt.domain.usecase

import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelConfiguration
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.repository.SettingsRepository
import javax.inject.Inject

class LoadModelUseCase @Inject constructor(
    private val inferenceEngine: InferenceEngine,
    private val modelRepository: ModelRepository,
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(modelId: String): Result<Unit> = runCatching {
        val model = modelRepository.getModelById(modelId)
            ?: error("Model not found: $modelId")
        val path = model.localPath?.takeIf { model.isDownloaded }
            ?: error("Model '${model.name}' is not downloaded yet.")
        val settings = settingsRepository.getSettings()

        val config = ModelConfiguration(
            contextSize = settings.contextSize.coerceAtMost(model.contextLength),
            threadCount = settings.threadCount,
            gpuLayers = settings.gpuLayers,
            temperature = settings.temperature,
            topP = settings.topP,
            topK = settings.topK
        )
        inferenceEngine.loadModel(path, config)
    }
}
