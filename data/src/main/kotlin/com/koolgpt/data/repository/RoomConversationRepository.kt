package com.koolgpt.data.repository

import com.koolgpt.core.database.dao.ConversationDao
import com.koolgpt.core.database.dao.MessageDao
import com.koolgpt.data.local.toDomain
import com.koolgpt.data.local.toEntity
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.Conversation
import com.koolgpt.domain.model.MessageRole
import com.koolgpt.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RoomConversationRepository @Inject constructor(
    private val conversationDao: ConversationDao,
    private val messageDao: MessageDao
) : ConversationRepository {

    private val recoveredStaleMessages = AtomicBoolean(false)

    override fun observeConversations(): Flow<List<Conversation>> =
        conversationDao.observeAll()
            .onStart { recoverStaleStreamingIfNeeded() }
            .map { list -> list.map { it.toDomain() } }

    override fun searchConversations(query: String): Flow<List<Conversation>> =
        conversationDao.search(query).map { list -> list.map { it.toDomain() } }

    override fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messageDao.observeForConversation(conversationId).map { list -> list.map { it.toDomain() } }

    override suspend fun getMessages(conversationId: String): List<ChatMessage> =
        messageDao.getForConversation(conversationId).map { it.toDomain() }

    override suspend fun getConversation(conversationId: String): Conversation? =
        conversationDao.getById(conversationId)?.toDomain()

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
        conversationDao.upsert(created.toEntity())
        return created
    }

    override suspend fun updateConversationTitle(conversationId: String, title: String) {
        conversationDao.updateTitle(conversationId, title, System.currentTimeMillis())
    }

    override suspend fun togglePinConversation(conversationId: String) {
        conversationDao.togglePin(conversationId)
    }

    override suspend fun deleteConversation(conversationId: String) {
        conversationDao.deleteById(conversationId)
    }

    override suspend fun clearAllConversations() {
        conversationDao.deleteAll()
    }

    override suspend fun saveMessage(message: ChatMessage) {
        messageDao.upsert(message.toEntity())
        val convo = conversationDao.getById(message.conversationId)
        if (convo != null && convo.title == "New Chat" && message.role == MessageRole.USER) {
            val autoTitle = message.content.trim().take(40).ifBlank { convo.title }
            conversationDao.updateTitle(convo.id, autoTitle, message.createdAt)
        } else {
            conversationDao.touch(message.conversationId, message.createdAt)
        }
    }

    override suspend fun updateMessage(message: ChatMessage) {
        messageDao.upsert(message.toEntity())
        conversationDao.touch(message.conversationId, System.currentTimeMillis())
    }

    override suspend fun deleteMessage(messageId: String) {
        messageDao.deleteById(messageId)
    }

    override suspend fun deleteMessagesAfter(conversationId: String, timestamp: Long) {
        messageDao.deleteFromTimestamp(conversationId, timestamp)
    }

    private suspend fun recoverStaleStreamingIfNeeded() {
        if (recoveredStaleMessages.compareAndSet(false, true)) {
            messageDao.finalizeStaleStreamingMessages()
        }
    }
}
