package com.koolgpt.domain.usecase

import com.koolgpt.domain.model.Conversation
import com.koolgpt.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetConversationsUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository
) {
    operator fun invoke(query: String = ""): Flow<List<Conversation>> {
        return if (query.isBlank()) {
            conversationRepository.observeConversations()
        } else {
            conversationRepository.searchConversations(query.trim())
        }
    }
}
