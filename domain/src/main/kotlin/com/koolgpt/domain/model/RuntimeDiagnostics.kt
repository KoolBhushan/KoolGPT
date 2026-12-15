package com.koolgpt.domain.model

data class RuntimeDiagnostics(
    val activeBackendLabel: String = "CPU",
    val cpuThreadCount: Int = 6,
    val gpuAvailable: Boolean = false,
    val npuHardwareDetected: Boolean = false,
    val npuBackendActive: Boolean = false,
    val socModel: String = "Unknown",
    val loadedModelName: String? = null,
    val contextSize: Int = 0,
    val modelLoadTimeMs: Long? = null,
    val lastTtftMs: Long? = null,
    val lastTokensPerSecond: Float? = null,
    val lastTotalGenerationMs: Long? = null,
    val lastTokensGenerated: Int? = null,
    val nativeHeapMb: Long = 0L,
    val availableSystemRamMb: Long = 0L,
    val totalSystemRamMb: Long = 0L
)
