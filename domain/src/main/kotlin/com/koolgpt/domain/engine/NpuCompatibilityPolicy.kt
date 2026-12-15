package com.koolgpt.domain.engine

import com.koolgpt.domain.model.AiModel

sealed interface NpuCompatibilityResult {
    data object Compatible : NpuCompatibilityResult
    data class Incompatible(val reason: String) : NpuCompatibilityResult
}

/**
 * Evaluates whether a GGUF model meets documented Qualcomm Hexagon NPU
 * architecture and quantization constraints (e.g. Q4_0 / Q8_0).
 */
object NpuCompatibilityPolicy {
    private val supportedArchitectures = setOf("llama", "qwen2")
    private val supportedQuantizations = setOf("Q4_0", "Q8_0", "IQ4_NL")

    fun check(model: AiModel): NpuCompatibilityResult {
        val arch = model.architecture.lowercase()
        if (arch !in supportedArchitectures) {
            return NpuCompatibilityResult.Incompatible(
                "Architecture '${model.architecture}' is not verified for NPU offload; using CPU."
            )
        }
        val quant = model.quantization.uppercase()
        if (quant !in supportedQuantizations) {
            return NpuCompatibilityResult.Incompatible(
                "Quantization '$quant' requires CPU/GPU fallback (NPU expects Q4_0/Q8_0)."
            )
        }
        return NpuCompatibilityResult.Compatible
    }
}
