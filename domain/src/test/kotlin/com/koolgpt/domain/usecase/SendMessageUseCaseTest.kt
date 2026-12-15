package com.koolgpt.domain.usecase

import com.koolgpt.domain.engine.FormattedPrompt
import com.koolgpt.domain.engine.GenerationConfiguration
import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.GenerationMetrics
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelConfiguration
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.engine.PromptFormatter
import com.koolgpt.domain.model.AiModel
import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.ChatTemplateType
import com.koolgpt.domain.model.GenerationStatus
import com.koolgpt.domain.repository.ConversationRepository
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.repository.SettingsRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SendMessageUseCaseTest {

    @Test
    fun `sendMessage streams tokens and persists completed assistant message`() = runTest {
        val conversationRepo = mockk<ConversationRepository>(relaxed = true)
        val modelRepo = mockk<ModelRepository>()
        val settingsRepo = mockk<SettingsRepository>()
        val engine = mockk<InferenceEngine>()
        val formatter = mockk<PromptFormatter>()

        coEvery { conversationRepo.getMessages("c1") } returns emptyList()
        coEvery { settingsRepo.getSettings() } returns AppSettings()
        coEvery { modelRepo.getModelById(any()) } returns AiModel(
            id = "m1",
            name = "Test",
            description = "Test",
            repository = "repo",
            filename = "file.gguf",
            parameterCount = "1.5B",
            quantization = "Q4_K_M",
            architecture = "qwen2",
            sizeBytes = 100L,
            requiredRamBytes = 200L,
            chatTemplateType = ChatTemplateType.CHATML
        )
        every {
            formatter.format(any(), any(), any(), any(), any())
        } returns FormattedPrompt("prompt", listOf("<|im_end|>"), 1, false)
        every { engine.loadState } returns MutableStateFlow(ModelLoadState.Unloaded)
        every { engine.generate(any(), any()) } returns flowOf(
            GenerationEvent.Token("Hello "),
            GenerationEvent.Token("world"),
            GenerationEvent.Completed(GenerationMetrics(10, 50, 2, 40f))
        )

        val useCase = SendMessageUseCase(conversationRepo, modelRepo, settingsRepo, engine, formatter)
        val events = useCase("c1", "Hi").toList()

        assertEquals(3, events.size)
        assertTrue(events[0] is GenerationEvent.Token)
        assertTrue(events[2] is GenerationEvent.Completed)
        coVerify {
            conversationRepo.updateMessage(
                match { it.content == "Hello world" && it.status == GenerationStatus.COMPLETED }
            )
        }
    }
}
