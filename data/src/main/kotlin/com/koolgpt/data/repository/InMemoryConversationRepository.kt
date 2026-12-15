package com.koolgpt.data.repository

import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.Conversation
import com.koolgpt.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InMemoryConversationRepository @Inject constructor() : ConversationRepository {

    private val conversations = MutableStateFlow<List<Conversation>>(emptyList())
    private val messages = MutableStateFlow<Map<String, List<ChatMessage>>>(emptyMap())

    override fun observeConversations(): Flow<List<Conversation>> =
        conversations.map { list ->
            list.sortedWith(
                compareByDescending<Conversation> { it.isPinned }
                    .thenByDescending { it.updatedAt }
            )
        }

    override fun searchConversations(query: String): Flow<List<Conversation>> =
        observeConversations().map { list ->
            val q = query.lowercase()
            list.filter { convo ->
                convo.title.lowercase().contains(q) ||
                    messages.value[convo.id].orEmpty().any { it.content.lowercase().contains(q) }
            }
        }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messages.map { map -> map[conversationId].orEmpty().sortedBy { it.createdAt } }

    override suspend fun getMessages(conversationId: String): List<ChatMessage> =
        messages.value[conversationId].orEmpty().sortedBy { it.createdAt }

    override suspend fun getConversation(conversationId: String): Conversation? =
        conversations.value.firstOrNull { it.id == conversationId }

    override suspend fun createConversation(title: String, modelId: String?): Conversation {
        val now = System.currentTimeMillis()
        val created = Conversation(
            id = UUID.randomUUID().toString(),
            title = title,
            createdAt = now,
            updatedAt = now,
            isPinned = false,
            modelId = modelId
        )
        conversations.update { it + created }
        return created
    }

    override suspend fun updateConversationTitle(conversationId: String, title: String) {
        val now = System.currentTimeMillis()
        conversations.update { list ->
            list.map { if (it.id == conversationId) it.copy(title = title, updatedAt = now) else it }
        }
    }

    override suspend fun togglePinConversation(conversationId: String) {
        conversations.update { list ->
            list.map { if (it.id == conversationId) it.copy(isPinned = !it.isPinned) else it }
        }
    }

    override suspend fun deleteConversation(conversationId: String) {
        conversations.update { list -> list.filterNot { it.id == conversationId } }
        messages.update { map -> map - conversationId }
    }

    override suspend fun clearAllConversations() {
        conversations.value = emptyList()
        messages.value = emptyMap()
    }

    override suspend fun saveMessage(message: ChatMessage) {
        messages.update { map ->
            val current = map[message.conversationId].orEmpty()
            map + (message.conversationId to (current + message))
        }
        touchConversation(message.conversationId, message.createdAt)
    }

    override suspend fun updateMessage(message: ChatMessage) {
        messages.update { map ->
            val current = map[message.conversationId].orEmpty()
            val updated = current.map { if (it.id == message.id) message else it }
            map + (message.conversationId to updated)
        }
        touchConversation(message.conversationId, System.currentTimeMillis())
    }

    override suspend fun deleteMessage(messageId: String) {
        messages.update { map ->
            map.mapValues { (_, list) -> list.filterNot { it.id == messageId } }
        }
    }

    override suspend fun deleteMessagesAfter(conversationId: String, timestamp: Long) {
        messages.update { map ->
            val current = map[conversationId].orEmpty()
            map + (conversationId to current.filter { it.createdAt < timestamp })
        }
    }

    private fun touchConversation(conversationId: String, timestamp: Long) {
        conversations.update { list ->
            list.map { convo ->
                if (convo.id == conversationId) {
                    val autoTitle = if (convo.title == "New Chat") {
                        messages.value[conversationId]
                            ?.firstOrNull()
                            ?.content
                            ?.take(40)
                            ?.ifBlank { convo.title }
                            ?: convo.title
                    } else {
                        convo.title
                    }
                    convo.copy(title = autoTitle, updatedAt = timestamp)
                } else {
                    convo
                }
            }
        }
    }
}
