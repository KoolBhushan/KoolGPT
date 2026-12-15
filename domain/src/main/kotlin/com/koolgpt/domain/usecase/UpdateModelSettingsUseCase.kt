package com.koolgpt.domain.usecase

import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.repository.SettingsRepository
import javax.inject.Inject

class UpdateModelSettingsUseCase @Inject constructor(
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke(transform: (AppSettings) -> AppSettings) {
        settingsRepository.updateSettings(transform)
    }
}
