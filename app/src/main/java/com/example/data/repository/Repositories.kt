package com.example.data.repository

import com.example.data.ai.AiEngine
import com.example.data.dao.*
import com.example.data.entity.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ChatRepository(
    private val chatDao: ChatDao,
    private val aiEngine: AiEngine
) {
    fun getConversations(): Flow<List<ChatConversation>> = chatDao.getConversations()

    suspend fun createNewConversation(title: String): String {
        val id = UUID.randomUUID().toString()
        chatDao.insertConversation(ChatConversation(id, title, System.currentTimeMillis()))
        return id
    }

    suspend fun deleteConversation(id: String) {
        chatDao.deleteConversation(id)
        chatDao.clearMessagesForConversation(id)
    }

    fun getMessages(conversationId: String): Flow<List<ChatMessage>> {
        return chatDao.getMessagesForConversation(conversationId)
    }

    suspend fun sendChatMessage(conversationId: String, messageText: String, currentHistory: List<ChatMessage>): Result<String> {
        val userMsg = ChatMessage(
            conversationId = conversationId,
            role = "user",
            content = messageText,
            timestamp = System.currentTimeMillis()
        )
        chatDao.insertMessage(userMsg)

        // Generate response using selected AI Engine
        val result = aiEngine.generateResponse(messageText, currentHistory)
        if (result.isSuccess) {
            val responseText = result.getOrThrow()
            val aiMsg = ChatMessage(
                conversationId = conversationId,
                role = "model",
                content = responseText,
                timestamp = System.currentTimeMillis()
            )
            chatDao.insertMessage(aiMsg)
            return Result.success(responseText)
        }
        return result
    }
}

class AutomationRepository(private val automationDao: AutomationDao) {
    fun getRules(): Flow<List<AutomationRule>> = automationDao.getRules()

    suspend fun addRule(triggerType: String, triggerValue: String, actionType: String, actionValue: String) {
        val rule = AutomationRule(
            triggerType = triggerType,
            triggerValue = triggerValue,
            actionType = actionType,
            actionValue = actionValue,
            isActive = true
        )
        automationDao.insertRule(rule)
    }

    suspend fun deleteRule(id: Int) {
        automationDao.deleteRule(id)
    }

    suspend fun toggleRule(id: Int, isActive: Boolean) {
        automationDao.updateRuleActiveState(id, isActive)
    }
}

class ClipboardRepository(private val clipboardDao: ClipboardDao) {
    fun getHistory(): Flow<List<ClipboardItem>> = clipboardDao.getClipboardHistory()

    suspend fun addClipboardItem(text: String) {
        if (text.trim().isNotEmpty()) {
            clipboardDao.insertClipboard(
                ClipboardItem(
                    content = text,
                    timestamp = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun clearHistory() {
        clipboardDao.clearClipboardHistory()
    }
}

class NotificationRepository(
    private val notificationDao: NotificationDao,
    private val aiEngine: AiEngine
) {
    fun getLogs(): Flow<List<NotificationLog>> = notificationDao.getLogs()

    suspend fun logNotification(title: String, body: String, packageName: String) {
        // Automatically categorize based on packages or title keyword matching
        val category = when {
            packageName.contains("chat") || packageName.contains("sms") || packageName.contains("whatsapp") || packageName.contains("discord") || packageName.contains("telegram") -> "Social"
            packageName.contains("work") || packageName.contains("slack") || packageName.contains("teams") || packageName.contains("email") || packageName.contains("gmail") -> "Work"
            packageName.contains("bank") || packageName.contains("pay") || packageName.contains("finance") || packageName.contains("wallet") -> "Finance"
            packageName.contains("system") || packageName.contains("android") -> "System"
            else -> "Other"
        }

        val importance = when {
            body.lowercase().contains("critical") || body.lowercase().contains("urgent") || body.lowercase().contains("otp") || body.lowercase().contains("verification") -> "HIGH"
            category == "Social" || category == "Work" -> "MEDIUM"
            else -> "LOW"
        }

        val log = NotificationLog(
            title = title,
            body = body,
            packageName = packageName,
            category = category,
            importance = importance,
            timestamp = System.currentTimeMillis()
        )
        notificationDao.insertLog(log)
    }

    suspend fun summarizeAll(notifications: List<NotificationLog>): String {
        val result = aiEngine.summarizeNotifications(notifications)
        return result.getOrDefault("Could not generate summary at this time.")
    }

    suspend fun clearLogs() {
        notificationDao.clearLogs()
    }
}
