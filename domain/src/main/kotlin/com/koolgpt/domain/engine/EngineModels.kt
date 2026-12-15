package com.koolgpt.domain.engine

import com.koolgpt.domain.model.InferenceBackend

data class ModelConfiguration(
    val contextSize: Int = 4096,
    val threadCount: Int = 6,
    val gpuLayers: Int = 0,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val topK: Int = 40
)

data class GenerationConfiguration(
    val maxTokens: Int = 1024,
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val topK: Int = 40,
    val repeatPenalty: Float = 1.1f,
    val stopSequences: List<String> = emptyList()
)

data class GenerationMetrics(
    val timeToFirstTokenMs: Long,
    val totalTimeMs: Long,
    val tokensGenerated: Int,
    val tokensPerSecond: Float,
    val backendUsed: InferenceBackend = InferenceBackend.CPU
)

sealed interface GenerationEvent {
    data class Token(val text: String) : GenerationEvent
    data class Completed(val metrics: GenerationMetrics) : GenerationEvent
    data class Error(val message: String, val cause: Throwable? = null) : GenerationEvent
}

sealed interface ModelLoadState {
    data object Unloaded : ModelLoadState
    data class Loading(val modelName: String, val progress: Float = 0f) : ModelLoadState
    data class Loaded(val modelName: String, val modelPath: String) : ModelLoadState
    data class Error(val message: String) : ModelLoadState
}
