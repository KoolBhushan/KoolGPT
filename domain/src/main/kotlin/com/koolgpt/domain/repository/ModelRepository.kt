package com.koolgpt.domain.repository

import com.koolgpt.domain.model.AiModel
import kotlinx.coroutines.flow.Flow

interface ModelRepository {
    fun observeModels(): Flow<List<AiModel>>
    suspend fun getModelById(modelId: String): AiModel?
    suspend fun getDefaultModel(): AiModel?
    suspend fun setDefaultModel(modelId: String)
    suspend fun downloadModel(modelId: String)
    suspend fun pauseDownload(modelId: String)
    suspend fun cancelDownload(modelId: String)
    suspend fun deleteModelFiles(modelId: String)
    suspend fun getTotalStorageUsedBytes(): Long
}
