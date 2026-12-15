package com.koolgpt.domain.engine

import com.koolgpt.domain.model.RuntimeDiagnostics
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface InferenceEngine {
    val loadState: StateFlow<ModelLoadState>
    val diagnostics: StateFlow<RuntimeDiagnostics>

    suspend fun loadModel(
        modelPath: String,
        configuration: ModelConfiguration
    )

    fun generate(
        prompt: String,
        configuration: GenerationConfiguration
    ): Flow<GenerationEvent>

    suspend fun stopGeneration()

    suspend fun unloadModel()

    fun isModelLoaded(): Boolean
}
