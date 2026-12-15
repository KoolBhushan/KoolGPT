package com.koolgpt.domain.repository

import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.Conversation
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    fun observeConversations(): Flow<List<Conversation>>
    fun searchConversations(query: String): Flow<List<Conversation>>
    fun observeMessages(conversationId: String): Flow<List<ChatMessage>>
    suspend fun getMessages(conversationId: String): List<ChatMessage>
    suspend fun getConversation(conversationId: String): Conversation?
    suspend fun createConversation(title: String, modelId: String?): Conversation
    suspend fun updateConversationTitle(conversationId: String, title: String)
    suspend fun togglePinConversation(conversationId: String)
    suspend fun deleteConversation(conversationId: String)
    suspend fun clearAllConversations()
    suspend fun saveMessage(message: ChatMessage)
    suspend fun updateMessage(message: ChatMessage)
    suspend fun deleteMessage(messageId: String)
    suspend fun deleteMessagesAfter(conversationId: String, timestamp: Long)
}
