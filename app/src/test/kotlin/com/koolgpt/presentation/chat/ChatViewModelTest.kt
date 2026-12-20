package com.koolgpt.presentation.chat

import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.GenerationMetrics
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.Conversation
import com.koolgpt.domain.model.RuntimeDiagnostics
import com.koolgpt.domain.repository.ConversationRepository
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.repository.SettingsRepository
import com.koolgpt.domain.usecase.LoadModelUseCase
import com.koolgpt.domain.usecase.SendMessageUseCase
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `sendMessage creates conversation when null and clears input`() = runTest(testDispatcher) {
        val convoRepo = mockk<ConversationRepository>(relaxed = true)
        val modelRepo = mockk<ModelRepository>(relaxed = true)
        val settingsRepo = mockk<SettingsRepository>(relaxed = true)
        val engine = mockk<InferenceEngine>(relaxed = true)
        val sendUseCase = mockk<SendMessageUseCase>()
        val loadUseCase = mockk<LoadModelUseCase>(relaxed = true)

        every { engine.loadState } returns MutableStateFlow(ModelLoadState.Unloaded)
        every { engine.diagnostics } returns MutableStateFlow(RuntimeDiagnostics())
        every { engine.isModelLoaded() } returns true
        coEvery { modelRepo.getDefaultModel() } returns null
        every { modelRepo.observeModels() } returns flowOf(emptyList())
        every { settingsRepo.observeSettings() } returns flowOf(AppSettings())
        every { convoRepo.observeMessages(any()) } returns flowOf(emptyList())
        coEvery { convoRepo.createConversation(any(), any()) } returns Conversation(
            id = "c-new",
            title = "New Chat",
            createdAt = 1L,
            updatedAt = 1L
        )
        every { sendUseCase("c-new", "Hello") } returns flowOf(
            GenerationEvent.Token("Hi"),
            GenerationEvent.Completed(GenerationMetrics(5, 20, 1, 50f))
        )

        val viewModel = ChatViewModel(convoRepo, modelRepo, settingsRepo, engine, sendUseCase, loadUseCase)
        viewModel.onInputChanged("Hello")
        viewModel.sendMessage()
        advanceUntilIdle()

        assertEquals("", viewModel.uiState.value.inputText)
        assertFalse(viewModel.uiState.value.isGenerating)
        coVerify { convoRepo.createConversation("New Chat", null) }
    }

    @Test
    fun `stopGeneration delegates to inferenceEngine`() = runTest(testDispatcher) {
        val convoRepo = mockk<ConversationRepository>(relaxed = true)
        val modelRepo = mockk<ModelRepository>(relaxed = true)
        val settingsRepo = mockk<SettingsRepository>(relaxed = true)
        val engine = mockk<InferenceEngine>(relaxed = true)
        val sendUseCase = mockk<SendMessageUseCase>(relaxed = true)
        val loadUseCase = mockk<LoadModelUseCase>(relaxed = true)

        every { engine.loadState } returns MutableStateFlow(ModelLoadState.Unloaded)
        every { engine.diagnostics } returns MutableStateFlow(RuntimeDiagnostics())
        every { engine.isModelLoaded() } returns true
        coEvery { modelRepo.getDefaultModel() } returns null
        every { modelRepo.observeModels() } returns flowOf(emptyList())
        every { settingsRepo.observeSettings() } returns flowOf(AppSettings())

        val viewModel = ChatViewModel(convoRepo, modelRepo, settingsRepo, engine, sendUseCase, loadUseCase)
        viewModel.stopGeneration()
        advanceUntilIdle()

        coVerify { engine.stopGeneration() }
    }
}
