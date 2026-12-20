package com.koolgpt.data.repository

import com.koolgpt.core.database.dao.ModelDao
import com.koolgpt.data.local.toDomain
import com.koolgpt.data.local.toEntity
import com.koolgpt.data.model.DefaultModelCatalogue
import com.koolgpt.data.remote.DownloadOutcome
import com.koolgpt.data.remote.GgufModelDownloader
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.AiModel
import com.koolgpt.domain.model.ModelDownloadState
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomModelRepository @Inject constructor(
    private val modelDao: ModelDao,
    private val downloader: GgufModelDownloader,
    private val inferenceEngine: InferenceEngine,
    private val settingsRepository: SettingsRepository
) : ModelRepository {

    private data class RuntimeDownloadStatus(
        val state: ModelDownloadState,
        val progress: Float = 0f,
        val error: String? = null
    )

    private val seedMutex = Mutex()
    @Volatile
    private var seeded = false

    private val runtimeStates = MutableStateFlow<Map<String, RuntimeDownloadStatus>>(emptyMap())
    private val pauseFlags = ConcurrentHashMap.newKeySet<String>()
    private val cancelFlags = ConcurrentHashMap.newKeySet<String>()

    override fun observeModels(): Flow<List<AiModel>> = combine(
        modelDao.observeAll().onStart { ensureSeeded() },
        runtimeStates
    ) { entities, statuses ->
        entities.map { entity ->
            val runtime = statuses[entity.id]
            val partFile = downloader.partFile(entity.filename)
            val derivedState = when {
                runtime != null -> runtime.state
                entity.isDownloaded -> ModelDownloadState.DOWNLOADED
                partFile.exists() && partFile.length() > 0L -> ModelDownloadState.PAUSED
                else -> ModelDownloadState.NOT_DOWNLOADED
            }
            val derivedProgress = when {
                runtime != null -> runtime.progress
                entity.isDownloaded -> 1f
                partFile.exists() && entity.sizeBytes > 0L ->
                    (partFile.length().toFloat() / entity.sizeBytes.toFloat()).coerceIn(0f, 0.99f)
                else -> 0f
            }
            entity.toDomain(
                downloadState = derivedState,
                downloadProgress = derivedProgress
            ).copy(downloadError = runtime?.error)
        }
    }

    override suspend fun getModelById(modelId: String): AiModel? {
        ensureSeeded()
        return modelDao.getById(modelId)?.toDomain()
    }

    override suspend fun getDefaultModel(): AiModel? {
        ensureSeeded()
        val defaultEntity = modelDao.getDefault()
        if (defaultEntity != null && defaultEntity.isDownloaded) {
            return defaultEntity.toDomain()
        }
        return modelDao.observeAll().first()
            .firstOrNull { it.isDownloaded }
            ?.toDomain()
            ?: defaultEntity?.toDomain()
    }

    override suspend fun setDefaultModel(modelId: String) {
        ensureSeeded()
        modelDao.setDefault(modelId)
        settingsRepository.updateSettings { it.copy(defaultModelId = modelId) }
    }

    override suspend fun downloadModel(modelId: String) {
        ensureSeeded()
        val model = modelDao.getById(modelId) ?: return
        pauseFlags.remove(modelId)
        cancelFlags.remove(modelId)

        setRuntimeStatus(modelId, RuntimeDownloadStatus(ModelDownloadState.DOWNLOADING, 0f))

        val outcome = downloader.download(
            repository = model.repository,
            filename = model.filename,
            expectedSizeBytes = model.sizeBytes,
            shouldPause = { pauseFlags.contains(modelId) },
            shouldCancel = { cancelFlags.contains(modelId) },
            onProgress = { progress ->
                setRuntimeStatus(modelId, RuntimeDownloadStatus(ModelDownloadState.DOWNLOADING, progress))
            }
        )

        when (outcome) {
            is DownloadOutcome.Completed -> {
                modelDao.upsert(
                    model.copy(
                        isDownloaded = true,
                        localPath = outcome.file.absolutePath,
                        sizeBytes = outcome.actualBytes
                    )
                )
                setRuntimeStatus(modelId, RuntimeDownloadStatus(ModelDownloadState.DOWNLOADED, 1f))
            }
            DownloadOutcome.Paused -> {
                val partLen = downloader.partFile(model.filename).length()
                val progress = if (model.sizeBytes > 0L) {
                    (partLen.toFloat() / model.sizeBytes.toFloat()).coerceIn(0f, 0.99f)
                } else 0f
                setRuntimeStatus(modelId, RuntimeDownloadStatus(ModelDownloadState.PAUSED, progress))
            }
            DownloadOutcome.Cancelled -> {
                setRuntimeStatus(modelId, RuntimeDownloadStatus(ModelDownloadState.NOT_DOWNLOADED, 0f))
            }
            is DownloadOutcome.Failed -> {
                setRuntimeStatus(
                    modelId,
                    RuntimeDownloadStatus(
                        state = ModelDownloadState.ERROR,
                        progress = 0f,
                        error = outcome.message
                    )
                )
            }
        }
    }

    override suspend fun pauseDownload(modelId: String) {
        pauseFlags.add(modelId)
    }

    override suspend fun cancelDownload(modelId: String) {
        cancelFlags.add(modelId)
        modelDao.getById(modelId)?.let { entity ->
            downloader.partFile(entity.filename).delete()
        }
        setRuntimeStatus(modelId, RuntimeDownloadStatus(ModelDownloadState.NOT_DOWNLOADED, 0f))
    }

    override suspend fun deleteModelFiles(modelId: String) {
        ensureSeeded()
        val entity = modelDao.getById(modelId) ?: return

        val loadState = inferenceEngine.loadState.value
        if (loadState is ModelLoadState.Loaded && loadState.modelPath == entity.localPath) {
            inferenceEngine.unloadModel()
        }

        entity.localPath?.let { File(it).delete() }
        downloader.targetFile(entity.filename).delete()
        downloader.partFile(entity.filename).delete()

        modelDao.upsert(
            entity.copy(
                isDownloaded = false,
                localPath = null
            )
        )
        setRuntimeStatus(modelId, RuntimeDownloadStatus(ModelDownloadState.NOT_DOWNLOADED, 0f))
    }

    override suspend fun getTotalStorageUsedBytes(): Long {
        ensureSeeded()
        return downloader.modelsDir()
            .listFiles()
            ?.filter { it.isFile }
            ?.sumOf { it.length() }
            ?: 0L
    }

    private suspend fun ensureSeeded() {
        if (seeded) return
        seedMutex.withLock {
            if (seeded) return
            val existing = modelDao.observeAll().first()
            if (existing.isEmpty()) {
                modelDao.upsertAll(DefaultModelCatalogue.initialModels.map { it.toEntity() })
            } else {
                val existingIds = existing.map { it.id }.toSet()
                val newModels = DefaultModelCatalogue.initialModels
                    .filterNot { it.id in existingIds }
                    .map { it.toEntity() }
                if (newModels.isNotEmpty()) {
                    modelDao.upsertAll(newModels)
                }

                // Reconcile disk state so deleted files aren't marked downloaded.
                existing.forEach { entity ->
                    if (entity.isDownloaded) {
                        val fileExists = entity.localPath?.let { File(it).exists() } == true
                        if (!fileExists) {
                            modelDao.upsert(entity.copy(isDownloaded = false, localPath = null))
                        }
                    }
                }
            }
            seeded = true
        }
    }

    private fun setRuntimeStatus(modelId: String, status: RuntimeDownloadStatus) {
        runtimeStates.update { it + (modelId to status) }
    }
}
