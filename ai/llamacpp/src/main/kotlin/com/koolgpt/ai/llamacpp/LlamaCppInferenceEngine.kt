package com.koolgpt.ai.llamacpp

import android.app.ActivityManager
import android.content.Context
import android.os.Debug
import com.koolgpt.core.common.DispatcherProvider
import com.koolgpt.domain.engine.GenerationConfiguration
import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.GenerationMetrics
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelConfiguration
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.RuntimeDiagnostics
import dagger.hilt.android.qualifiers.ApplicationContext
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
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LlamaCppInferenceEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val ggufValidator: GgufValidator,
    private val capabilityProber: HardwareCapabilityProber
) : InferenceEngine {

    private val bridge = LlamaCppNativeBridge()
    private val engineMutex = Mutex()
    private val cancelRequested = AtomicBoolean(false)
    private val capabilities = capabilityProber.probe()

    private val _loadState = MutableStateFlow<ModelLoadState>(ModelLoadState.Unloaded)
    override val loadState: StateFlow<ModelLoadState> = _loadState.asStateFlow()

    private val _diagnostics = MutableStateFlow(
        readSystemMemory(
            RuntimeDiagnostics(
                socModel = capabilities.socModel,
                npuHardwareDetected = capabilities.npuHardwareDetected,
                npuBackendActive = false
            )
        )
    )
    override val diagnostics: StateFlow<RuntimeDiagnostics> = _diagnostics.asStateFlow()

    @Volatile
    private var loadedPath: String? = null

    @Volatile
    private var activeGpuLayers: Int = 0

    @Volatile
    private var activeGpuAvailable: Boolean = false

    override suspend fun loadModel(
        modelPath: String,
        configuration: ModelConfiguration
    ) = withContext(dispatchers.io) {
        engineMutex.withLock {
            val file = File(modelPath)
            val modelName = file.name.ifBlank { modelPath.substringAfterLast('/') }

            when (val validation = ggufValidator.validate(file)) {
                is GgufValidationResult.Invalid -> {
                    _loadState.value = ModelLoadState.Error(validation.reason)
                    throw IllegalArgumentException(validation.reason)
                }
                GgufValidationResult.Valid -> Unit
            }

            if (!LlamaCppNativeBridge.ensureLoaded()) {
                val msg = "Native llama.cpp library could not be loaded on this device."
                _loadState.value = ModelLoadState.Error(msg)
                throw IllegalStateException(msg)
            }

            _loadState.value = ModelLoadState.Loading(modelName = modelName, progress = 0.2f)
            val openClCacheDir = File(context.cacheDir, "opencl_cache").apply { mkdirs() }.absolutePath
            bridge.nativeInit(context.applicationInfo.nativeLibraryDir, openClCacheDir)

            val registeredBackends = runCatching { bridge.nativeGetActiveBackend() }.getOrDefault("CPU")
            val gpuAvailable = registeredBackends.contains("Vulkan", ignoreCase = true) ||
                registeredBackends.contains("OpenCL", ignoreCase = true)
            val npuBackendActive = registeredBackends.contains("HTP", ignoreCase = true) ||
                registeredBackends.contains("Hexagon", ignoreCase = true) ||
                registeredBackends.contains("QNN", ignoreCase = true)
            var effectiveGpuLayers = if (gpuAvailable) configuration.gpuLayers else 0

            _loadState.value = ModelLoadState.Loading(modelName = modelName, progress = 0.5f)
            val loadStartMs = System.currentTimeMillis()
            var rc = bridge.nativeLoadModel(
                modelPath = file.absolutePath,
                contextSize = configuration.contextSize,
                threadCount = configuration.threadCount,
                gpuLayers = effectiveGpuLayers
            )

            // Safe CPU fallback if GPU layer allocation fails on device
            if (rc != 0 && effectiveGpuLayers > 0) {
                Timber.w("GPU offload load failed (rc=$rc, layers=$effectiveGpuLayers); retrying on CPU")
                effectiveGpuLayers = 0
                rc = bridge.nativeLoadModel(
                    modelPath = file.absolutePath,
                    contextSize = configuration.contextSize,
                    threadCount = configuration.threadCount,
                    gpuLayers = 0
                )
            }
            val loadElapsedMs = System.currentTimeMillis() - loadStartMs

            if (rc != 0) {
                val msg = when (rc) {
                    2 -> "Failed to load GGUF model (unsupported or corrupted file)."
                    3 -> "Failed to allocate inference context (insufficient RAM for context size)."
                    else -> "Native model load failed with code $rc."
                }
                loadedPath = null
                activeGpuLayers = 0
                activeGpuAvailable = false
                _loadState.value = ModelLoadState.Error(msg)
                throw IllegalStateException(msg)
            }

            val actualCtx = runCatching { bridge.nativeGetContextSize() }.getOrDefault(configuration.contextSize)
            loadedPath = file.absolutePath
            activeGpuLayers = effectiveGpuLayers
            activeGpuAvailable = gpuAvailable
            _loadState.value = ModelLoadState.Loaded(
                modelName = modelName,
                modelPath = file.absolutePath
            )
            _diagnostics.update { current ->
                readSystemMemory(
                    current.copy(
                        activeBackendLabel = registeredBackends,
                        cpuThreadCount = configuration.threadCount,
                        gpuAvailable = gpuAvailable,
                        npuHardwareDetected = capabilities.npuHardwareDetected,
                        npuBackendActive = npuBackendActive,
                        socModel = capabilities.socModel,
                        loadedModelName = modelName,
                        contextSize = actualCtx,
                        modelLoadTimeMs = loadElapsedMs
                    )
                )
            }
        }
    }

    override fun generate(
        prompt: String,
        configuration: GenerationConfiguration
    ): Flow<GenerationEvent> = flow {
        if (!isModelLoaded()) {
            emit(GenerationEvent.Error("No local GGUF model is loaded. Download and select a model first."))
            return@flow
        }

        cancelRequested.set(false)
        engineMutex.withLock {
            val samplerRc = bridge.nativeCreateSampler(
                temperature = configuration.temperature,
                topP = configuration.topP,
                topK = configuration.topK,
                repeatPenalty = configuration.repeatPenalty
            )
            if (samplerRc != 0) {
                emit(GenerationEvent.Error("Failed to initialize token sampler."))
                return@withLock
            }

            val evalRc = bridge.nativeEvalPrompt(prompt)
            if (evalRc != 0) {
                emit(GenerationEvent.Error("Prompt evaluation failed (code $evalRc)."))
                return@withLock
            }

            val startMs = System.currentTimeMillis()
            var firstTokenMs = 0L
            var tokensGenerated = 0
            val accumulated = StringBuilder()

            while (currentCoroutineContext().isActive &&
                !cancelRequested.get() &&
                tokensGenerated < configuration.maxTokens
            ) {
                val piece = bridge.nativeGenerateNextToken() ?: break
                if (piece.isEmpty()) continue

                val hitStop = configuration.stopSequences.any { stop ->
                    (accumulated.toString() + piece).contains(stop)
                }
                if (hitStop) break

                if (tokensGenerated == 0) {
                    firstTokenMs = System.currentTimeMillis() - startMs
                }
                tokensGenerated++
                accumulated.append(piece)
                emit(GenerationEvent.Token(piece))
            }

            val totalMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val tps = tokensGenerated * 1000f / totalMs.toFloat()
            val usedBackend = if (activeGpuAvailable && activeGpuLayers > 0) {
                InferenceBackend.OPENCL
            } else {
                InferenceBackend.CPU
            }
            val metrics = GenerationMetrics(
                timeToFirstTokenMs = firstTokenMs,
                totalTimeMs = totalMs,
                tokensGenerated = tokensGenerated,
                tokensPerSecond = tps,
                backendUsed = usedBackend
            )

            _diagnostics.update { current ->
                readSystemMemory(
                    current.copy(
                        lastTtftMs = firstTokenMs,
                        lastTokensPerSecond = tps,
                        lastTotalGenerationMs = totalMs,
                        lastTokensGenerated = tokensGenerated
                    )
                )
            }

            emit(GenerationEvent.Completed(metrics))
        }
    }.flowOn(dispatchers.io)

    override suspend fun stopGeneration() {
        cancelRequested.set(true)
    }

    override suspend fun unloadModel() = withContext(dispatchers.io) {
        cancelRequested.set(true)
        engineMutex.withLock {
            if (LlamaCppNativeBridge.ensureLoaded()) {
                try {
                    bridge.nativeUnload()
                } catch (t: Throwable) {
                    Timber.w(t, "Error unloading native llama.cpp model")
                }
            }
            loadedPath = null
            _loadState.value = ModelLoadState.Unloaded
            _diagnostics.update { current ->
                readSystemMemory(
                    current.copy(
                        loadedModelName = null,
                        contextSize = 0
                    )
                )
            }
        }
    }

    override fun isModelLoaded(): Boolean = loadedPath != null

    private fun readSystemMemory(base: RuntimeDiagnostics): RuntimeDiagnostics {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val mb = 1024L * 1024L
        return base.copy(
            nativeHeapMb = Debug.getNativeHeapAllocatedSize() / mb,
            availableSystemRamMb = memInfo.availMem / mb,
            totalSystemRamMb = memInfo.totalMem / mb
        )
    }
}
