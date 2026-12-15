package com.koolgpt.domain.model

enum class MessageRole {
    SYSTEM,
    USER,
    ASSISTANT
}

enum class GenerationStatus {
    IDLE,
    STREAMING,
    COMPLETED,
    CANCELLED,
    ERROR
}

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val role: MessageRole,
    val content: String,
    val createdAt: Long,
    val status: GenerationStatus = GenerationStatus.COMPLETED,
    val tokenCount: Int? = null,
    val tokensPerSecond: Float? = null
)
