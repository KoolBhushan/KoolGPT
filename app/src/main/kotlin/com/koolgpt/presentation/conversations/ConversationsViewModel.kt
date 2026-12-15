package com.koolgpt.presentation.conversations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.koolgpt.domain.model.Conversation
import com.koolgpt.domain.repository.ConversationRepository
import com.koolgpt.domain.usecase.DeleteConversationUseCase
import com.koolgpt.domain.usecase.GetConversationsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConversationsUiState(
    val query: String = "",
    val conversations: List<Conversation> = emptyList()
)

@HiltViewModel
class ConversationsViewModel @Inject constructor(
    private val getConversationsUseCase: GetConversationsUseCase,
    private val deleteConversationUseCase: DeleteConversationUseCase,
    private val conversationRepository: ConversationRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    private val conversationsFlow = searchQuery.flatMapLatest { query ->
        getConversationsUseCase(query)
    }

    val uiState: StateFlow<ConversationsUiState> = combine(
        searchQuery,
        conversationsFlow
    ) { query, list ->
        ConversationsUiState(query = query, conversations = list)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ConversationsUiState()
    )

    fun onQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun togglePin(conversationId: String) {
        viewModelScope.launch {
            conversationRepository.togglePinConversation(conversationId)
        }
    }

    fun renameConversation(conversationId: String, newTitle: String) {
        val trimmed = newTitle.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            conversationRepository.updateConversationTitle(conversationId, trimmed)
        }
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            deleteConversationUseCase(conversationId)
        }
    }
}
