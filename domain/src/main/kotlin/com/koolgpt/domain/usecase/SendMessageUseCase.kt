package com.koolgpt.domain.usecase

import com.koolgpt.domain.engine.GenerationConfiguration
import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.PromptFormatter
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.ChatTemplateType
import com.koolgpt.domain.model.GenerationStatus
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.MessageRole
import com.koolgpt.domain.repository.ConversationRepository
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.repository.SettingsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID
import javax.inject.Inject

class SendMessageUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val modelRepository: ModelRepository,
    private val settingsRepository: SettingsRepository,
    private val inferenceEngine: InferenceEngine,
    private val promptFormatter: PromptFormatter
) {
    operator fun invoke(
        conversationId: String,
        userText: String
    ): Flow<GenerationEvent> = flow {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return@flow

        val now = System.currentTimeMillis()
        val userMessage = ChatMessage(
            id = UUID.randomUUID().toString(),
            conversationId = conversationId,
            role = MessageRole.USER,
            content = trimmed,
            createdAt = now,
            status = GenerationStatus.COMPLETED
        )
        conversationRepository.saveMessage(userMessage)

        val settings = settingsRepository.getSettings()
        val activeModel = settings.defaultModelId?.let { modelRepository.getModelById(it) }
            ?: modelRepository.getDefaultModel()

        val existingHistory = conversationRepository.getMessages(conversationId)
            .filter { it.status == GenerationStatus.COMPLETED || it.status == GenerationStatus.CANCELLED }

        val assistantMessageId = UUID.randomUUID().toString()
        val assistantPlaceholder = ChatMessage(
            id = assistantMessageId,
            conversationId = conversationId,
            role = MessageRole.ASSISTANT,
            content = "",
            createdAt = now + 1,
            status = GenerationStatus.STREAMING
        )
        conversationRepository.saveMessage(assistantPlaceholder)

        val templateType = if (settings.selectedBackend == InferenceBackend.AICORE) {
            ChatTemplateType.PLAIN
        } else {
            activeModel?.chatTemplateType ?: ChatTemplateType.CHATML
        }

        val formatted = promptFormatter.format(
            systemPrompt = settings.systemPrompt,
            messages = existingHistory,
            templateType = templateType,
            maxContextTokens = settings.contextSize,
            reservedOutputTokens = settings.maxTokens
        )

        val genConfig = GenerationConfiguration(
            maxTokens = settings.maxTokens,
            temperature = settings.temperature,
            topP = settings.topP,
            topK = settings.topK,
            repeatPenalty = settings.repeatPenalty,
            stopSequences = formatted.stopSequences
        )

        val buffer = StringBuilder()
        try {
            inferenceEngine.generate(formatted.prompt, genConfig).collect { event ->
                when (event) {
                    is GenerationEvent.Token -> {
                        buffer.append(event.text)
                        conversationRepository.updateMessage(
                            assistantPlaceholder.copy(
                                content = buffer.toString(),
                                status = GenerationStatus.STREAMING
                            )
                        )
                        emit(event)
                    }
                    is GenerationEvent.Completed -> {
                        conversationRepository.updateMessage(
                            assistantPlaceholder.copy(
                                content = buffer.toString(),
                                status = GenerationStatus.COMPLETED,
                                tokenCount = event.metrics.tokensGenerated,
                                tokensPerSecond = event.metrics.tokensPerSecond
                            )
                        )
                        emit(event)
                    }
                    is GenerationEvent.Error -> {
                        conversationRepository.updateMessage(
                            assistantPlaceholder.copy(
                                content = buffer.toString().ifBlank { event.message },
                                status = GenerationStatus.ERROR
                            )
                        )
                        emit(event)
                    }
                }
            }
        } catch (ce: CancellationException) {
            conversationRepository.updateMessage(
                assistantPlaceholder.copy(
                    content = buffer.toString(),
                    status = GenerationStatus.CANCELLED
                )
            )
            throw ce
        }
    }
}
