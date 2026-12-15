package com.koolgpt.ai.api.mock

import com.koolgpt.domain.engine.GenerationConfiguration
import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.GenerationMetrics
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelConfiguration
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.RuntimeDiagnostics
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Phase 1 simulated inference engine so the UI, streaming, cancellation,
 * and Clean Architecture boundaries can be exercised before Phase 2 llama.cpp JNI integration.
 */
@Singleton
class MockInferenceEngine @Inject constructor() : InferenceEngine {

    private val mutex = Mutex()
    private val _loadState = MutableStateFlow<ModelLoadState>(ModelLoadState.Unloaded)
    override val loadState: StateFlow<ModelLoadState> = _loadState.asStateFlow()

    private val _diagnostics = MutableStateFlow(RuntimeDiagnostics())
    override val diagnostics: StateFlow<RuntimeDiagnostics> = _diagnostics.asStateFlow()

    private val cancelRequested = AtomicBoolean(false)
    @Volatile
    private var loadedModelPath: String? = null

    override suspend fun loadModel(modelPath: String, configuration: ModelConfiguration) {
        mutex.withLock {
            val modelName = modelPath.substringAfterLast('/')
            _loadState.value = ModelLoadState.Loading(modelName = modelName, progress = 0.25f)
            delay(180)
            _loadState.value = ModelLoadState.Loading(modelName = modelName, progress = 0.75f)
            delay(180)
            loadedModelPath = modelPath
            _loadState.value = ModelLoadState.Loaded(modelName = modelName, modelPath = modelPath)
        }
    }

    override fun generate(
        prompt: String,
        configuration: GenerationConfiguration
    ): Flow<GenerationEvent> = flow {
        if (!isModelLoaded()) {
            loadModel("mock://models/qwen2.5-1.5b-instruct-q4_k_m.gguf", ModelConfiguration())
        }

        cancelRequested.set(false)
        val startMs = System.currentTimeMillis()
        var firstTokenMs = 0L

        val userExcerpt = extractLastUserTurn(prompt)
        val response = buildMockResponse(userExcerpt)
        val tokens = response.split(Regex("(?<=\\s)"))

        var count = 0
        for (token in tokens) {
            if (cancelRequested.get() || count >= configuration.maxTokens) {
                break
            }
            delay(28)
            if (count == 0) {
                firstTokenMs = System.currentTimeMillis() - startMs
            }
            count++
            emit(GenerationEvent.Token(token))
        }

        val totalMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val tps = count * 1000f / totalMs.toFloat()
        emit(
            GenerationEvent.Completed(
                GenerationMetrics(
                    timeToFirstTokenMs = firstTokenMs,
                    totalTimeMs = totalMs,
                    tokensGenerated = count,
                    tokensPerSecond = tps,
                    backendUsed = InferenceBackend.CPU
                )
            )
        )
    }

    override suspend fun stopGeneration() {
        cancelRequested.set(true)
    }

    override suspend fun unloadModel() {
        mutex.withLock {
            cancelRequested.set(true)
            loadedModelPath = null
            _loadState.value = ModelLoadState.Unloaded
        }
    }

    override fun isModelLoaded(): Boolean = loadedModelPath != null

    private fun extractLastUserTurn(prompt: String): String {
        val marker = "<|im_start|>user\n"
        val idx = prompt.lastIndexOf(marker)
        if (idx >= 0) {
            val after = prompt.substring(idx + marker.length)
            return after.substringBefore("<|im_end|>").trim()
        }
        return prompt.takeLast(120).trim()
    }

    private fun buildMockResponse(userQuery: String): String {
        return buildString {
            append("Here is a **Phase 1 local preview** response for:\n")
            append("> $userQuery\n\n")
            append("KoolGPT is running with its Clean Architecture + MVVM foundation. ")
            append("Token streaming, cancellation, and conversation state are active:\n\n")
            append("```kotlin\n")
            append("val engine: InferenceEngine = LlamaCppInferenceEngine()\n")
            append("engine.generate(prompt, config).collect { event ->\n")
            append("    // Streams tokens directly on-device in Phase 2\n")
            append("}\n")
            append("```\n\n")
            append("Once Phase 2 integrates `llama.cpp` via JNI/NDK, this stream will be powered by your local GGUF model completely offline.")
        }
    }
}
