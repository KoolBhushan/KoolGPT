package com.koolgpt.ai.api.prompt

import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.ChatTemplateType
import com.koolgpt.domain.model.MessageRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DefaultPromptFormatterTest {

    private val formatter = DefaultPromptFormatter(ChatTemplateManager())

    @Test
    fun `format preserves system prompt and ChatML order`() {
        val messages = listOf(
            ChatMessage("1", "c1", MessageRole.USER, "Hello", 1L),
            ChatMessage("2", "c1", MessageRole.ASSISTANT, "Hi there!", 2L),
            ChatMessage("3", "c1", MessageRole.USER, "How are you?", 3L)
        )

        val result = formatter.format(
            systemPrompt = "You are KoolGPT.",
            messages = messages,
            templateType = ChatTemplateType.CHATML,
            maxContextTokens = 2048,
            reservedOutputTokens = 512
        )

        assertFalse(result.wasTruncated)
        assertEquals(3, result.includedMessageCount)
        assertTrue(result.prompt.startsWith("<|im_start|>system\nYou are KoolGPT.<|im_end|>"))
        assertTrue(result.prompt.endsWith("<|im_start|>assistant\n"))
        assertTrue(result.stopSequences.contains("<|im_end|>"))
    }

    @Test
    fun `format truncates oldest messages first while keeping latest user turn`() {
        val longOld = "A".repeat(1200)
        val messages = listOf(
            ChatMessage("1", "c1", MessageRole.USER, longOld, 1L),
            ChatMessage("2", "c1", MessageRole.ASSISTANT, longOld, 2L),
            ChatMessage("3", "c1", MessageRole.USER, "Latest question", 3L)
        )

        val result = formatter.format(
            systemPrompt = "System",
            messages = messages,
            templateType = ChatTemplateType.LLAMA3,
            maxContextTokens = 512,
            reservedOutputTokens = 256
        )

        assertTrue(result.wasTruncated)
        assertTrue(result.prompt.contains("Latest question"))
        assertFalse(result.prompt.contains(longOld))
    }
}
