package com.koolgpt.ai.api.prompt

import com.koolgpt.domain.engine.FormattedPrompt
import com.koolgpt.domain.engine.PromptFormatter
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.ChatTemplateType
import com.koolgpt.domain.model.MessageRole
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DefaultPromptFormatter @Inject constructor(
    private val templateManager: ChatTemplateManager
) : PromptFormatter {

    override fun format(
        systemPrompt: String,
        messages: List<ChatMessage>,
        templateType: ChatTemplateType,
        maxContextTokens: Int,
        reservedOutputTokens: Int
    ): FormattedPrompt {
        val spec = templateManager.specFor(templateType)
        val inputBudgetTokens = (maxContextTokens - reservedOutputTokens).coerceAtLeast(256)

        val systemSegment = if (systemPrompt.isNotBlank()) {
            spec.formatSystem(systemPrompt.trim())
        } else {
            ""
        }

        val conversationMessages = messages.filter { it.role != MessageRole.SYSTEM && it.content.isNotBlank() }
        var usedTokens = estimateTokens(systemSegment) + estimateTokens(spec.assistantPrefix)

        val selectedReversed = mutableListOf<String>()
        var wasTruncated = false

        // Always keep the most recent messages first, working backwards.
        for (index in conversationMessages.indices.reversed()) {
            val msg = conversationMessages[index]
            val formattedMsg = templateManager.formatMessage(msg.role, msg.content.trim(), spec)
            val msgTokens = estimateTokens(formattedMsg)

            val isLatestUserMessage = index == conversationMessages.lastIndex && msg.role == MessageRole.USER
            if (usedTokens + msgTokens <= inputBudgetTokens || isLatestUserMessage) {
                selectedReversed.add(formattedMsg)
                usedTokens += msgTokens
            } else {
                wasTruncated = true
                break
            }
        }

        val fullPrompt = buildString {
            append(systemSegment)
            for (segment in selectedReversed.asReversed()) {
                append(segment)
            }
            append(spec.assistantPrefix)
        }

        return FormattedPrompt(
            prompt = fullPrompt,
            stopSequences = spec.stopSequences,
            includedMessageCount = selectedReversed.size,
            wasTruncated = wasTruncated
        )
    }

    private fun estimateTokens(text: String): Int {
        if (text.isEmpty()) return 0
        return ((text.length + 3) / 4).coerceAtLeast(1)
    }
}
