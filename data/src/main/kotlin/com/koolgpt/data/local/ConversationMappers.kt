package com.koolgpt.data.local

import com.koolgpt.core.database.entity.ConversationEntity
import com.koolgpt.core.database.entity.MessageEntity
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.Conversation
import com.koolgpt.domain.model.GenerationStatus
import com.koolgpt.domain.model.MessageRole

internal fun ConversationEntity.toDomain(): Conversation = Conversation(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    modelId = modelId
)

internal fun Conversation.toEntity(): ConversationEntity = ConversationEntity(
    id = id,
    title = title,
    createdAt = createdAt,
    updatedAt = updatedAt,
    isPinned = isPinned,
    modelId = modelId
)

internal fun MessageEntity.toDomain(): ChatMessage = ChatMessage(
    id = id,
    conversationId = conversationId,
    role = MessageRole.entries.firstOrNull { it.name == role } ?: MessageRole.USER,
    content = content,
    createdAt = createdAt,
    status = GenerationStatus.entries.firstOrNull { it.name == generationStatus }
        ?: GenerationStatus.COMPLETED,
    tokenCount = tokenCount,
    tokensPerSecond = tokensPerSecond
)

internal fun ChatMessage.toEntity(): MessageEntity = MessageEntity(
    id = id,
    conversationId = conversationId,
    role = role.name,
    content = content,
    createdAt = createdAt,
    generationStatus = status.name,
    tokenCount = tokenCount,
    tokensPerSecond = tokensPerSecond
)
