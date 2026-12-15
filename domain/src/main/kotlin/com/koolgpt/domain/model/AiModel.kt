package com.koolgpt.domain.model

enum class ModelDownloadState {
    NOT_DOWNLOADED,
    DOWNLOADING,
    PAUSED,
    DOWNLOADED,
    ERROR
}

enum class ChatTemplateType {
    CHATML,
    LLAMA3,
    GEMMA,
    PLAIN
}

data class AiModel(
    val id: String,
    val name: String,
    val description: String,
    val repository: String,
    val filename: String,
    val localPath: String? = null,
    val parameterCount: String,
    val quantization: String,
    val architecture: String,
    val sizeBytes: Long,
    val requiredRamBytes: Long,
    val contextLength: Int = 4096,
    val chatTemplateType: ChatTemplateType = ChatTemplateType.CHATML,
    val isDownloaded: Boolean = false,
    val isDefault: Boolean = false,
    val downloadState: ModelDownloadState = ModelDownloadState.NOT_DOWNLOADED,
    val downloadProgress: Float = 0f,
    val downloadError: String? = null
)
