package com.koolgpt.data.repository

import com.koolgpt.data.model.DefaultModelCatalogue
import com.koolgpt.domain.model.AiModel
import com.koolgpt.domain.model.ModelDownloadState
import com.koolgpt.domain.repository.ModelRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemoryModelRepository @Inject constructor() : ModelRepository {

    private val models = MutableStateFlow(DefaultModelCatalogue.initialModels)
    private val cancelledDownloads = ConcurrentHashMap.newKeySet<String>()

    override fun observeModels(): Flow<List<AiModel>> = models.asStateFlow()

    override suspend fun getModelById(modelId: String): AiModel? =
        models.value.firstOrNull { it.id == modelId }

    override suspend fun getDefaultModel(): AiModel? =
        models.value.firstOrNull { it.isDefault } ?: models.value.firstOrNull { it.isDownloaded }

    override suspend fun setDefaultModel(modelId: String) {
        models.update { list ->
            list.map { it.copy(isDefault = it.id == modelId) }
        }
    }

    override suspend fun downloadModel(modelId: String) {
        cancelledDownloads.remove(modelId)
        updateModel(modelId) {
            it.copy(downloadState = ModelDownloadState.DOWNLOADING, downloadProgress = 0f)
        }
        for (step in 1..10) {
            if (cancelledDownloads.contains(modelId)) {
                updateModel(modelId) {
                    it.copy(downloadState = ModelDownloadState.NOT_DOWNLOADED, downloadProgress = 0f)
                }
                return
            }
            delay(150)
            updateModel(modelId) {
                it.copy(downloadProgress = step / 10f)
            }
        }
        updateModel(modelId) { model ->
            model.copy(
                isDownloaded = true,
                localPath = "mock://models/${model.filename}",
                downloadState = ModelDownloadState.DOWNLOADED,
                downloadProgress = 1f
            )
        }
    }

    override suspend fun pauseDownload(modelId: String) {
        cancelledDownloads.add(modelId)
    }

    override suspend fun cancelDownload(modelId: String) {
        cancelledDownloads.add(modelId)
    }

    override suspend fun deleteModelFiles(modelId: String) {
        updateModel(modelId) { model ->
            model.copy(
                isDownloaded = false,
                isDefault = false,
                localPath = null,
                downloadState = ModelDownloadState.NOT_DOWNLOADED,
                downloadProgress = 0f
            )
        }
    }

    override suspend fun getTotalStorageUsedBytes(): Long =
        models.value.filter { it.isDownloaded }.sumOf { it.sizeBytes }

    private fun updateModel(modelId: String, transform: (AiModel) -> AiModel) {
        models.update { list ->
            list.map { if (it.id == modelId) transform(it) else it }
        }
    }
}
