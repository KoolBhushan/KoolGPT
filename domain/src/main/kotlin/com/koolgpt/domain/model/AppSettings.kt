package com.koolgpt.domain.model

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class InferenceBackend {
    CPU,
    OPENCL,
    VULKAN,
    NPU,
    AICORE
}

data class AppSettings(
    val defaultModelId: String? = "qwen2.5-1.5b-instruct-q4_k_m",
    val temperature: Float = 0.7f,
    val topP: Float = 0.9f,
    val topK: Int = 40,
    val repeatPenalty: Float = 1.1f,
    val maxTokens: Int = 1024,
    val contextSize: Int = 4096,
    val threadCount: Int = 6,
    val gpuLayers: Int = 24,
    val selectedBackend: InferenceBackend = InferenceBackend.CPU,
    val systemPrompt: String = DEFAULT_SYSTEM_PROMPT,
    val themeMode: ThemeMode = ThemeMode.SYSTEM
) {
    companion object {
        const val DEFAULT_SYSTEM_PROMPT =
            "You are KoolGPT, a direct, accurate, and objective personal AI assistant. " +
                "Answer precisely what was asked without unnecessary disclaimers, lecturing, or filler. " +
                "If you are uncertain, state what is uncertain rather than inventing facts."
    }
}

data class RuntimeStatus(
    val activeBackend: InferenceBackend = InferenceBackend.CPU,
    val cpuThreadCount: Int = 6,
    val gpuAvailable: Boolean = false,
    val npuAvailable: Boolean = false,
    val loadedModelName: String? = null,
    val contextSize: Int = 0,
    val estimatedMemoryMb: Long = 0L,
    val isGenerating: Boolean = false
)
