package com.koolgpt.di

import com.koolgpt.ai.aicore.AiCoreInferenceEngine
import com.koolgpt.ai.llamacpp.LlamaCppInferenceEngine
import com.koolgpt.core.common.DispatcherProvider
import com.koolgpt.domain.engine.GenerationConfiguration
import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelConfiguration
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.RuntimeDiagnostics
import com.koolgpt.domain.repository.SettingsRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoutingInferenceEngine @Inject constructor(
    private val llamaCppEngine: LlamaCppInferenceEngine,
    private val aiCoreEngine: AiCoreInferenceEngine,
    private val settingsRepository: SettingsRepository,
    dispatchers: DispatcherProvider
) : InferenceEngine {

    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)

    private val useAiCoreFlow = settingsRepository.observeSettings()
        .map { it.selectedBackend == InferenceBackend.AICORE }
        .distinctUntilChanged()

    @OptIn(ExperimentalCoroutinesApi::class)
    override val loadState: StateFlow<ModelLoadState> = useAiCoreFlow
        .flatMapLatest { useAiCore ->
            if (useAiCore) aiCoreEngine.loadState else llamaCppEngine.loadState
        }
        .stateIn(scope, SharingStarted.Eagerly, ModelLoadState.Unloaded)

    @OptIn(ExperimentalCoroutinesApi::class)
    override val diagnostics: StateFlow<RuntimeDiagnostics> = useAiCoreFlow
        .flatMapLatest { useAiCore ->
            if (useAiCore) aiCoreEngine.diagnostics else llamaCppEngine.diagnostics
        }
        .stateIn(scope, SharingStarted.Eagerly, RuntimeDiagnostics())

    override suspend fun loadModel(modelPath: String, configuration: ModelConfiguration) {
        activeEngine().loadModel(modelPath, configuration)
    }

    override fun generate(
        prompt: String,
        configuration: GenerationConfiguration
    ): Flow<GenerationEvent> = kotlinx.coroutines.flow.flow {
        activeEngine().generate(prompt, configuration).collect { emit(it) }
    }

    override suspend fun stopGeneration() {
        llamaCppEngine.stopGeneration()
        aiCoreEngine.stopGeneration()
    }

    override suspend fun unloadModel() {
        activeEngine().unloadModel()
    }

    override fun isModelLoaded(): Boolean = loadState.value is ModelLoadState.Loaded

    private suspend fun activeEngine(): InferenceEngine {
        val backend = settingsRepository.getSettings().selectedBackend
        return if (backend == InferenceBackend.AICORE) aiCoreEngine else llamaCppEngine
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class InferenceModule {

    @Binds
    @Singleton
    abstract fun bindInferenceEngine(impl: RoutingInferenceEngine): InferenceEngine
}
