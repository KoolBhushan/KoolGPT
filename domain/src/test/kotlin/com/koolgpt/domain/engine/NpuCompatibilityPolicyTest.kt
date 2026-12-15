package com.koolgpt.domain.engine

import com.koolgpt.domain.model.AiModel
import org.junit.Assert.assertTrue
import org.junit.Test

class NpuCompatibilityPolicyTest {

    private fun sampleModel(arch: String, quant: String) = AiModel(
        id = "m1",
        name = "Test",
        description = "desc",
        repository = "repo",
        filename = "model.gguf",
        parameterCount = "1.5B",
        quantization = quant,
        architecture = arch,
        sizeBytes = 1000L,
        requiredRamBytes = 2000L
    )

    @Test
    fun `Q4_0 llama model is NPU compatible`() {
        val result = NpuCompatibilityPolicy.check(sampleModel("llama", "Q4_0"))
        assertTrue(result is NpuCompatibilityResult.Compatible)
    }

    @Test
    fun `Q4_K_M qwen2 model falls back to CPU`() {
        val result = NpuCompatibilityPolicy.check(sampleModel("qwen2", "Q4_K_M"))
        assertTrue(result is NpuCompatibilityResult.Incompatible)
    }
}
