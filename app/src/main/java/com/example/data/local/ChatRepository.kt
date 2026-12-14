package com.example.data.local

import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatDao: ChatDao) {
    val conversations: Flow<List<ConversationEntity>> = chatDao.observeConversations()

    fun observeMessages(conversationId: Long): Flow<List<MessageEntity>> =
        chatDao.observeMessages(conversationId)

    suspend fun getMessagesSnapshot(conversationId: Long): List<MessageEntity> =
        chatDao.getMessagesSnapshot(conversationId)

    suspend fun getConversation(conversationId: Long): ConversationEntity? =
        chatDao.getConversationById(conversationId)

    suspend fun createConversation(title: String, personaId: String): Long {
        val now = System.currentTimeMillis()
        return chatDao.insertConversation(
            ConversationEntity(
                title = title,
                personaId = personaId,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    suspend fun renameConversation(conversationId: Long, title: String) {
        chatDao.updateConversationTitle(conversationId, title, System.currentTimeMillis())
    }

    suspend fun setConversationPersona(conversationId: Long, personaId: String) {
        chatDao.updateConversationPersona(conversationId, personaId, System.currentTimeMillis())
    }

    suspend fun deleteConversation(conversationId: Long) {
        chatDao.deleteConversation(conversationId)
    }

    suspend fun clearAllConversations() {
        chatDao.deleteAllConversations()
    }

    suspend fun addMessage(
        conversationId: Long,
        role: String,
        content: String,
        modelLabel: String = "",
        hasImageAttachment: Boolean = false
    ): Long {
        val now = System.currentTimeMillis()
        chatDao.touchConversation(conversationId, now)
        return chatDao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                role = role,
                content = content,
                modelLabel = modelLabel,
                hasImageAttachment = hasImageAttachment,
                timestamp = now
            )
        )
    }

    suspend fun updateMessage(messageId: Long, content: String, modelLabel: String) {
        chatDao.updateMessageContent(messageId, content, modelLabel)
    }

    suspend fun deleteMessage(messageId: Long) {
        chatDao.deleteMessage(messageId)
    }
}
