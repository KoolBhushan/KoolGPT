package com.koolgpt.ai.aicore

import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import com.google.mlkit.genai.prompt.GenerativeModel
import com.google.mlkit.genai.prompt.TextPart
import com.google.mlkit.genai.prompt.generateContentRequest
import com.koolgpt.core.common.DispatcherProvider
import com.koolgpt.domain.engine.GenerationConfiguration
import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.GenerationMetrics
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelConfiguration
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.RuntimeDiagnostics
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Optional Android AICore (Gemini Nano) inference engine powered by ML Kit GenAI Prompt API.
 * Intended for supported flagship devices (e.g. Samsung Galaxy S24 Ultra) with AICore installed.
 */
@Singleton
class AiCoreInferenceEngine @Inject constructor(
    private val dispatchers: DispatcherProvider
) : InferenceEngine {

    private val mutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)

    private val _loadState = MutableStateFlow<ModelLoadState>(ModelLoadState.Unloaded)
    override val loadState: StateFlow<ModelLoadState> = _loadState.asStateFlow()

    private val _diagnostics = MutableStateFlow(
        RuntimeDiagnostics(
            activeBackendLabel = BACKEND_LABEL,
            cpuThreadCount = 0,
            gpuAvailable = false,
            npuHardwareDetected = true,
            npuBackendActive = false
        )
    )
    override val diagnostics: StateFlow<RuntimeDiagnostics> = _diagnostics.asStateFlow()

    @Volatile
    private var client: GenerativeModel? = null

    @Volatile
    private var ready = false

    override suspend fun loadModel(
        modelPath: String,
        configuration: ModelConfiguration
    ) = withContext(dispatchers.io) {
        mutex.withLock {
            val startMs = System.currentTimeMillis()
            val activeClient = client ?: Generation.getClient().also { client = it }
            _loadState.value = ModelLoadState.Loading(MODEL_NAME, 0.1f)

            val status = try {
                activeClient.checkStatus()
            } catch (t: Throwable) {
                ready = false
                val detail = t.message.orEmpty()
                val msg = if (detail.contains("606") || detail.contains("FEATURE_NOT_FOUND", ignoreCase = true)) {
                    "Gemini Nano (AICore) is not provisioned for third-party apps on this device firmware (error 606)."
                } else {
                    "AICore unavailable: ${detail.ifBlank { "unknown error" }}"
                }
                _loadState.value = ModelLoadState.Error(msg)
                throw IllegalStateException(msg, t)
            }

            when (status) {
                FeatureStatus.UNAVAILABLE -> {
                    ready = false
                    val msg = "Gemini Nano (AICore) is unavailable on this device."
                    _loadState.value = ModelLoadState.Error(msg)
                    throw IllegalStateException(msg)
                }
                FeatureStatus.DOWNLOADABLE, FeatureStatus.DOWNLOADING -> {
                    _loadState.value = ModelLoadState.Loading(MODEL_NAME, 0.25f)
                    var lastBytes = 0L
                    activeClient.download().collect { dlStatus ->
                        when (dlStatus) {
                            is DownloadStatus.DownloadStarted -> {
                                _loadState.value = ModelLoadState.Loading(MODEL_NAME, 0.3f)
                            }
                            is DownloadStatus.DownloadProgress -> {
                                lastBytes = dlStatus.totalBytesDownloaded
                                val approx = (0.3f + (lastBytes / 1_500_000_000f) * 0.65f).coerceIn(0.3f, 0.95f)
                                _loadState.value = ModelLoadState.Loading(MODEL_NAME, approx)
                            }
                            DownloadStatus.DownloadCompleted -> Unit
                            is DownloadStatus.DownloadFailed -> {
                                val errMsg = "AICore model download failed: ${dlStatus.e.message}"
                                ready = false
                                _loadState.value = ModelLoadState.Error(errMsg)
                                throw IllegalStateException(errMsg, dlStatus.e)
                            }
                        }
                    }
                }
                FeatureStatus.AVAILABLE -> Unit
            }

            val elapsedMs = System.currentTimeMillis() - startMs
            ready = true
            _loadState.value = ModelLoadState.Loaded(MODEL_NAME, AICORE_URI)
            _diagnostics.update {
                it.copy(
                    activeBackendLabel = BACKEND_LABEL,
                    npuHardwareDetected = true,
                    npuBackendActive = true,
                    loadedModelName = MODEL_NAME,
                    contextSize = DEFAULT_AICORE_CONTEXT,
                    modelLoadTimeMs = elapsedMs
                )
            }
        }
    }

    override fun generate(
        prompt: String,
        configuration: GenerationConfiguration
    ): Flow<GenerationEvent> = flow {
        if (!isModelLoaded()) {
            loadModel(AICORE_URI, ModelConfiguration())
        }

        val activeClient = client ?: run {
            emit(GenerationEvent.Error("AICore client is not initialized."))
            return@flow
        }

        cancelRequested.set(false)
        val startMs = System.currentTimeMillis()
        var firstTokenMs = 0L
        var chunks = 0

        try {
            val request = generateContentRequest(TextPart(prompt)) {
                temperature = configuration.temperature
                topK = configuration.topK
                maxOutputTokens = configuration.maxTokens
            }

            activeClient.generateContentStream(request).collect { response ->
                if (!currentCoroutineContext().isActive || cancelRequested.get()) {
                    throw kotlinx.coroutines.CancellationException("Generation stopped by user")
                }
                val text = response.candidates.firstOrNull()?.text.orEmpty()
                if (text.isNotEmpty()) {
                    if (chunks == 0) {
                        firstTokenMs = System.currentTimeMillis() - startMs
                    }
                    chunks++
                    emit(GenerationEvent.Token(text))
                }
            }

            val totalMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val tps = chunks * 1000f / totalMs.toFloat()
            val metrics = GenerationMetrics(
                timeToFirstTokenMs = firstTokenMs,
                totalTimeMs = totalMs,
                tokensGenerated = chunks,
                tokensPerSecond = tps,
                backendUsed = InferenceBackend.AICORE
            )
            _diagnostics.update {
                it.copy(
                    lastTtftMs = firstTokenMs,
                    lastTokensPerSecond = tps,
                    lastTotalGenerationMs = totalMs,
                    lastTokensGenerated = chunks
                )
            }
            emit(GenerationEvent.Completed(metrics))
        } catch (ce: kotlinx.coroutines.CancellationException) {
            throw ce
        } catch (t: Throwable) {
            Timber.e(t, "AICore generation failed")
            emit(GenerationEvent.Error(t.message ?: "AICore generation failed.", t))
        }
    }.flowOn(dispatchers.io)

    override suspend fun stopGeneration() {
        cancelRequested.set(true)
    }

    override suspend fun unloadModel() = withContext(dispatchers.io) {
        cancelRequested.set(true)
        mutex.withLock {
            runCatching { client?.close() }
            client = null
            ready = false
            _loadState.value = ModelLoadState.Unloaded
            _diagnostics.update {
                it.copy(
                    npuBackendActive = false,
                    loadedModelName = null,
                    contextSize = 0
                )
            }
        }
    }

    override fun isModelLoaded(): Boolean = ready && client != null

    companion object {
        const val MODEL_NAME = "Gemini Nano (AICore)"
        const val AICORE_URI = "aicore://gemini-nano"
        const val BACKEND_LABEL = "AICore (Gemini Nano)"
        private const val DEFAULT_AICORE_CONTEXT = 2048
    }
}
