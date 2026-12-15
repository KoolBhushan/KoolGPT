package com.koolgpt.data.local

import com.koolgpt.core.database.entity.ModelEntity
import com.koolgpt.domain.model.AiModel
import com.koolgpt.domain.model.ChatTemplateType
import com.koolgpt.domain.model.ModelDownloadState

internal fun ModelEntity.toDomain(
    downloadState: ModelDownloadState = if (isDownloaded) {
        ModelDownloadState.DOWNLOADED
    } else {
        ModelDownloadState.NOT_DOWNLOADED
    },
    downloadProgress: Float = if (isDownloaded) 1f else 0f
): AiModel = AiModel(
    id = id,
    name = name,
    description = description,
    repository = repository,
    filename = filename,
    localPath = localPath,
    parameterCount = parameterCount,
    quantization = quantization,
    architecture = architecture,
    sizeBytes = sizeBytes,
    requiredRamBytes = requiredRamBytes,
    contextLength = contextLength,
    chatTemplateType = ChatTemplateType.entries.firstOrNull { it.name == chatTemplateType }
        ?: ChatTemplateType.CHATML,
    isDownloaded = isDownloaded,
    isDefault = isDefault,
    downloadState = downloadState,
    downloadProgress = downloadProgress
)

internal fun AiModel.toEntity(): ModelEntity = ModelEntity(
    id = id,
    name = name,
    description = description,
    repository = repository,
    filename = filename,
    localPath = localPath,
    parameterCount = parameterCount,
    sizeBytes = sizeBytes,
    requiredRamBytes = requiredRamBytes,
    contextLength = contextLength,
    quantization = quantization,
    architecture = architecture,
    chatTemplateType = chatTemplateType.name,
    isDownloaded = isDownloaded,
    isDefault = isDefault
)
