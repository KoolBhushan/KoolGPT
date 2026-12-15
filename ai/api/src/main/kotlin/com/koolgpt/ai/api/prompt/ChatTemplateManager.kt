package com.koolgpt.ai.api.prompt

import com.koolgpt.domain.model.ChatTemplateType
import com.koolgpt.domain.model.MessageRole
import javax.inject.Inject
import javax.inject.Singleton

data class ChatTemplateSpec(
    val stopSequences: List<String>,
    val formatSystem: (String) -> String,
    val formatUser: (String) -> String,
    val formatAssistant: (String) -> String,
    val assistantPrefix: String
)

@Singleton
class ChatTemplateManager @Inject constructor() {

    fun specFor(type: ChatTemplateType): ChatTemplateSpec = when (type) {
        ChatTemplateType.CHATML -> ChatTemplateSpec(
            stopSequences = listOf("<|im_end|>", "<|endoftext|>"),
            formatSystem = { "<|im_start|>system\n$it<|im_end|>\n" },
            formatUser = { "<|im_start|>user\n$it<|im_end|>\n" },
            formatAssistant = { "<|im_start|>assistant\n$it<|im_end|>\n" },
            assistantPrefix = "<|im_start|>assistant\n"
        )
        ChatTemplateType.LLAMA3 -> ChatTemplateSpec(
            stopSequences = listOf("<|eot_id|>", "<|end_of_text|>"),
            formatSystem = { "<|begin_of_text|><|start_header_id|>system<|end_header_id|>\n\n$it<|eot_id|>" },
            formatUser = { "<|start_header_id|>user<|end_header_id|>\n\n$it<|eot_id|>" },
            formatAssistant = { "<|start_header_id|>assistant<|end_header_id|>\n\n$it<|eot_id|>" },
            assistantPrefix = "<|start_header_id|>assistant<|end_header_id|>\n\n"
        )
        ChatTemplateType.GEMMA -> ChatTemplateSpec(
            stopSequences = listOf("<end_of_turn>", "<eos>"),
            formatSystem = { "<start_of_turn>user\n$it<end_of_turn>\n" },
            formatUser = { "<start_of_turn>user\n$it<end_of_turn>\n" },
            formatAssistant = { "<start_of_turn>model\n$it<end_of_turn>\n" },
            assistantPrefix = "<start_of_turn>model\n"
        )
        ChatTemplateType.PLAIN -> ChatTemplateSpec(
            stopSequences = listOf("\nUser:", "\nSystem:"),
            formatSystem = { "System: $it\n\n" },
            formatUser = { "User: $it\n" },
            formatAssistant = { "Assistant: $it\n" },
            assistantPrefix = "Assistant: "
        )
    }

    fun formatMessage(role: MessageRole, content: String, spec: ChatTemplateSpec): String {
        return when (role) {
            MessageRole.SYSTEM -> spec.formatSystem(content)
            MessageRole.USER -> spec.formatUser(content)
            MessageRole.ASSISTANT -> spec.formatAssistant(content)
        }
    }
}
