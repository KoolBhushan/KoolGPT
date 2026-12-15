package com.koolgpt.domain.engine

import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.ChatTemplateType

data class FormattedPrompt(
    val prompt: String,
    val stopSequences: List<String>,
    val includedMessageCount: Int,
    val wasTruncated: Boolean
)

interface PromptFormatter {
    fun format(
        systemPrompt: String,
        messages: List<ChatMessage>,
        templateType: ChatTemplateType,
        maxContextTokens: Int,
        reservedOutputTokens: Int
    ): FormattedPrompt
}
