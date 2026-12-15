package com.koolgpt.domain.usecase

import com.koolgpt.domain.repository.ModelRepository
import javax.inject.Inject

class DownloadModelUseCase @Inject constructor(
    private val modelRepository: ModelRepository
) {
    suspend operator fun invoke(modelId: String) {
        modelRepository.downloadModel(modelId)
    }
}
