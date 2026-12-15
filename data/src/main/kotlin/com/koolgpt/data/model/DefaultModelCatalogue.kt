package com.koolgpt.data.model

import com.koolgpt.domain.model.AiModel
import com.koolgpt.domain.model.ChatTemplateType
import com.koolgpt.domain.model.ModelDownloadState

object DefaultModelCatalogue {
    private const val MB = 1024L * 1024L
    private const val GB = 1024L * MB

    val initialModels: List<AiModel> = listOf(
        AiModel(
            id = "qwen2.5-0.5b-instruct-q4_k_m",
            name = "Qwen2.5 0.5B Instruct",
            description = "Lightweight baseline model for ultra-fast responses and minimal RAM usage.",
            repository = "Qwen/Qwen2.5-0.5B-Instruct-GGUF",
            filename = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            parameterCount = "0.5B",
            quantization = "Q4_K_M",
            architecture = "qwen2",
            sizeBytes = 491L * MB,
            requiredRamBytes = 1200L * MB,
            contextLength = 4096,
            chatTemplateType = ChatTemplateType.CHATML,
            isDownloaded = false,
            isDefault = false
        ),
        AiModel(
            id = "qwen2.5-1.5b-instruct-q4_k_m",
            name = "Qwen2.5 1.5B Instruct",
            description = "Balanced default model offering strong reasoning and fast on-device speed.",
            repository = "Qwen/Qwen2.5-1.5B-Instruct-GGUF",
            filename = "qwen2.5-1.5b-instruct-q4_k_m.gguf",
            localPath = null,
            parameterCount = "1.5B",
            quantization = "Q4_K_M",
            architecture = "qwen2",
            sizeBytes = 1120L * MB,
            requiredRamBytes = 2400L * MB,
            contextLength = 4096,
            chatTemplateType = ChatTemplateType.CHATML,
            isDownloaded = false,
            isDefault = true,
            downloadState = ModelDownloadState.NOT_DOWNLOADED,
            downloadProgress = 0f
        ),
        AiModel(
            id = "qwen2.5-3b-instruct-q4_k_m",
            name = "Qwen2.5 3B Instruct",
            description = "Higher-quality model well suited for 12 GB RAM devices like Galaxy S24 Ultra.",
            repository = "Qwen/Qwen2.5-3B-Instruct-GGUF",
            filename = "qwen2.5-3b-instruct-q4_k_m.gguf",
            parameterCount = "3B",
            quantization = "Q4_K_M",
            architecture = "qwen2",
            sizeBytes = 2L * GB + 100L * MB,
            requiredRamBytes = 4200L * MB,
            contextLength = 4096,
            chatTemplateType = ChatTemplateType.CHATML
        ),
        AiModel(
            id = "llama-3.2-1b-instruct-q4_k_m",
            name = "Llama 3.2 1B Instruct",
            description = "Lightweight Meta Llama 3.2 alternative optimized for mobile CPUs.",
            repository = "bartowski/Llama-3.2-1B-Instruct-GGUF",
            filename = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            parameterCount = "1B",
            quantization = "Q4_K_M",
            architecture = "llama",
            sizeBytes = 808L * MB,
            requiredRamBytes = 1800L * MB,
            contextLength = 4096,
            chatTemplateType = ChatTemplateType.LLAMA3
        ),
        AiModel(
            id = "llama-3.2-3b-instruct-q4_k_m",
            name = "Llama 3.2 3B Instruct",
            description = "High-capability Llama 3.2 model for quality comparison on Snapdragon 8 Gen 3.",
            repository = "bartowski/Llama-3.2-3B-Instruct-GGUF",
            filename = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            parameterCount = "3B",
            quantization = "Q4_K_M",
            architecture = "llama",
            sizeBytes = 2L * GB + 20L * MB,
            requiredRamBytes = 4000L * MB,
            contextLength = 4096,
            chatTemplateType = ChatTemplateType.LLAMA3
        )
    )
}
