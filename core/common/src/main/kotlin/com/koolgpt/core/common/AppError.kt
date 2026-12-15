package com.koolgpt.core.common

sealed interface AppError {
    val userMessage: String
    val technicalDetail: String?

    data class ModelMissing(
        override val userMessage: String = "Selected model file was not found.",
        override val technicalDetail: String? = null
    ) : AppError

    data class ModelCorrupted(
        override val userMessage: String = "The model file appears to be corrupted or incomplete.",
        override val technicalDetail: String? = null
    ) : AppError

    data class InsufficientMemory(
        override val userMessage: String = "Not enough available RAM to load this model.",
        override val technicalDetail: String? = null
    ) : AppError

    data class InferenceFailed(
        override val userMessage: String = "Failed to generate a response.",
        override val technicalDetail: String? = null
    ) : AppError

    data class Unknown(
        override val userMessage: String = "An unexpected error occurred.",
        override val technicalDetail: String? = null
    ) : AppError
}
