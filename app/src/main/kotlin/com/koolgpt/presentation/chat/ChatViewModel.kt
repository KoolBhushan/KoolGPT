package com.koolgpt.presentation.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koolgpt.domain.engine.GenerationEvent
import com.koolgpt.domain.engine.InferenceEngine
import com.koolgpt.domain.engine.ModelConfiguration
import com.koolgpt.domain.engine.ModelLoadState
import com.koolgpt.domain.model.AppSettings
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.InferenceBackend
import com.koolgpt.domain.model.MessageRole
import com.koolgpt.domain.repository.ConversationRepository
import com.koolgpt.domain.repository.ModelRepository
import com.koolgpt.domain.repository.SettingsRepository
import com.koolgpt.domain.usecase.LoadModelUseCase
import com.koolgpt.domain.usecase.SendMessageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChatUiState(
    val conversationId: String? = null,
    val conversationTitle: String = "New Chat",
    val messages: List<ChatMessage> = emptyList(),
    val inputText: String = "",
    val isGenerating: Boolean = false,
    val activeModelName: String = "No model",
    val modelLoadState: ModelLoadState = ModelLoadState.Unloaded,
    val errorMessage: String? = null
)

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val modelRepository: ModelRepository,
    private val settingsRepository: SettingsRepository,
    private val inferenceEngine: InferenceEngine,
    private val sendMessageUseCase: SendMessageUseCase,
    private val loadModelUseCase: LoadModelUseCase
) : ViewModel() {

    private val activeConversationId = MutableStateFlow<String?>(null)
    private val inputText = MutableStateFlow("")
    private val isGenerating = MutableStateFlow(false)
    private val errorMessage = MutableStateFlow<String?>(null)

    private var generationJob: Job? = null

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val messagesFlow = activeConversationId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else conversationRepository.observeMessages(id)
    }

    val uiState: StateFlow<ChatUiState> = combine(
        activeConversationId,
        messagesFlow,
        inputText,
        isGenerating,
        inferenceEngine.loadState,
        modelRepository.observeModels(),
        settingsRepository.observeSettings(),
        errorMessage
    ) { values ->
        val convoId = values[0] as String?
        @Suppress("UNCHECKED_CAST")
        val msgs = values[1] as List<ChatMessage>
        val input = values[2] as String
        val generating = values[3] as Boolean
        val loadState = values[4] as ModelLoadState
        @Suppress("UNCHECKED_CAST")
        val models = values[5] as List<com.koolgpt.domain.model.AiModel>
        val settings = values[6] as AppSettings
        val error = values[7] as String?

        val defaultModel = models.firstOrNull { it.isDefault } ?: models.firstOrNull { it.isDownloaded }
        val modelName = when {
            loadState is ModelLoadState.Loaded -> loadState.modelName
            loadState is ModelLoadState.Loading -> loadState.modelName
            settings.selectedBackend == InferenceBackend.AICORE -> "Gemini Nano (AICore)"
            else -> defaultModel?.name ?: "No model selected"
        }

        ChatUiState(
            conversationId = convoId,
            conversationTitle = msgs.firstOrNull()?.content?.take(32) ?: "New Chat",
            messages = msgs,
            inputText = input,
            isGenerating = generating,
            activeModelName = modelName,
            modelLoadState = loadState,
            errorMessage = error
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState()
    )

    init {
        viewModelScope.launch {
            if (!inferenceEngine.isModelLoaded()) {
                val settings = settingsRepository.getSettings()
                if (settings.selectedBackend == InferenceBackend.AICORE) {
                    runCatching {
                        inferenceEngine.loadModel("aicore://gemini-nano", ModelConfiguration())
                    }
                } else {
                    val defaultModel = modelRepository.getDefaultModel()
                    if (defaultModel != null) {
                        loadModelUseCase(defaultModel.id)
                    }
                }
            }
        }
    }

    fun openConversation(conversationId: String?) {
        if (conversationId != null && conversationId != activeConversationId.value) {
            activeConversationId.value = conversationId
        }
    }

    fun onInputChanged(text: String) {
        inputText.value = text
    }

    fun startNewChat() {
        stopGeneration()
        activeConversationId.value = null
        inputText.value = ""
        errorMessage.value = null
    }

    fun sendMessage(overrideText: String? = null) {
        val text = (overrideText ?: inputText.value).trim()
        if (text.isEmpty() || isGenerating.value) return

        if (overrideText == null) {
            inputText.value = ""
        }
        errorMessage.value = null

        generationJob = viewModelScope.launch {
            isGenerating.value = true
            try {
                val convoId = activeConversationId.value ?: run {
                    val model = modelRepository.getDefaultModel()
                    conversationRepository.createConversation("New Chat", model?.id).also {
                        activeConversationId.value = it.id
                    }.id
                }

                sendMessageUseCase(convoId, text).collect { event ->
                    if (event is GenerationEvent.Error) {
                        errorMessage.value = event.message
                    }
                }
            } catch (t: Throwable) {
                if (t !is kotlinx.coroutines.CancellationException) {
                    errorMessage.value = t.message ?: "Failed to generate response."
                }
            } finally {
                isGenerating.value = false
            }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        viewModelScope.launch {
            inferenceEngine.stopGeneration()
            isGenerating.value = false
        }
    }

    fun regenerateFrom(assistantMessage: ChatMessage) {
        if (isGenerating.value) return
        val convoId = activeConversationId.value ?: return
        viewModelScope.launch {
            val msgs = conversationRepository.getMessages(convoId)
            val index = msgs.indexOfFirst { it.id == assistantMessage.id }
            if (index <= 0) return@launch
            val precedingUser = msgs.subList(0, index).lastOrNull { it.role == MessageRole.USER }
                ?: return@launch
            conversationRepository.deleteMessagesAfter(convoId, precedingUser.createdAt)
            sendMessage(overrideText = precedingUser.content)
        }
    }

    fun editAndResubmit(userMessage: ChatMessage, newContent: String) {
        val trimmed = newContent.trim()
        if (trimmed.isEmpty() || isGenerating.value) return
        val convoId = activeConversationId.value ?: return
        viewModelScope.launch {
            conversationRepository.deleteMessagesAfter(convoId, userMessage.createdAt)
            sendMessage(overrideText = trimmed)
        }
    }

    fun deleteMessage(messageId: String) {
        viewModelScope.launch {
            conversationRepository.deleteMessage(messageId)
        }
    }

    fun dismissError() {
        errorMessage.value = null
    }
}
