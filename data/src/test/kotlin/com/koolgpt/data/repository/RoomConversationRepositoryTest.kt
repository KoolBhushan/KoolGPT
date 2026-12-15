package com.koolgpt.data.repository

import com.koolgpt.core.database.dao.ConversationDao
import com.koolgpt.core.database.dao.MessageDao
import com.koolgpt.core.database.entity.ConversationEntity
import com.koolgpt.domain.model.ChatMessage
import com.koolgpt.domain.model.GenerationStatus
import com.koolgpt.domain.model.MessageRole
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class RoomConversationRepositoryTest {

    @Test
    fun `saveMessage auto-titles New Chat conversation from first user message`() = runTest {
        val conversationDao = mockk<ConversationDao>(relaxed = true)
        val messageDao = mockk<MessageDao>(relaxed = true)
        coEvery { conversationDao.getById("c1") } returns ConversationEntity(
            id = "c1",
            title = "New Chat",
            createdAt = 100L,
            updatedAt = 100L,
            isPinned = false,
            modelId = null
        )

        val repo = RoomConversationRepository(conversationDao, messageDao)
        val msg = ChatMessage(
            id = "m1",
            conversationId = "c1",
            role = MessageRole.USER,
            content = "Explain Snapdragon 8 Gen 3 NPU",
            createdAt = 200L,
            status = GenerationStatus.COMPLETED
        )

        repo.saveMessage(msg)

        coVerify { messageDao.upsert(match { it.id == "m1" && it.content == msg.content }) }
        coVerify { conversationDao.updateTitle("c1", "Explain Snapdragon 8 Gen 3 NPU", 200L) }
    }

    @Test
    fun `createConversation persists entity and returns domain model`() = runTest {
        val conversationDao = mockk<ConversationDao>(relaxed = true)
        val messageDao = mockk<MessageDao>(relaxed = true)
        val repo = RoomConversationRepository(conversationDao, messageDao)

        val created = repo.createConversation("Test Chat", "model-1")

        assertEquals("Test Chat", created.title)
        assertEquals("model-1", created.modelId)
        coVerify { conversationDao.upsert(match { it.id == created.id && it.title == "Test Chat" }) }
    }
}
