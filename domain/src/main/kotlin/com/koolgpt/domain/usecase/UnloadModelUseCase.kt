package com.koolgpt.domain.usecase

import com.koolgpt.domain.engine.InferenceEngine
import javax.inject.Inject

class UnloadModelUseCase @Inject constructor(
    private val inferenceEngine: InferenceEngine
) {
    suspend operator fun invoke() {
        inferenceEngine.unloadModel()
    }
}
