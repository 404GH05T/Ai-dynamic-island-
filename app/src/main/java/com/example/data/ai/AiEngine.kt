package com.example.data.ai

import com.example.data.entity.ChatMessage
import com.example.data.entity.NotificationLog

interface AiEngine {
    val providerName: String
    
    suspend fun generateResponse(
        prompt: String, 
        history: List<ChatMessage> = emptyList()
    ): Result<String>

    suspend fun summarizeNotifications(
        notifications: List<NotificationLog>
    ): Result<String>

    suspend fun performOcr(
        simulatedImageText: String
    ): Result<String>

    suspend fun translateText(
        text: String, 
        targetLanguage: String
    ): Result<String>
}
