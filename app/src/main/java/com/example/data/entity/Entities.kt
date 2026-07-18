package com.example.data.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_conversations")
data class ChatConversation(
    @PrimaryKey val id: String,
    val title: String,
    val timestamp: Long
)

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val conversationId: String,
    val role: String, // "user" or "model"
    val content: String,
    val timestamp: Long
)

@Entity(tableName = "automation_rules")
data class AutomationRule(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val triggerType: String, // "HEADPHONE", "BATTERY", "LOCATION", "TIME", "CHARGING"
    val triggerValue: String, // "CONNECTED", "DISCONNECTED", "< 20", "HOME", "18:00", "CHARGING"
    val actionType: String, // "LAUNCH_APP", "BATTERY_SAVER", "WIFI", "PROFILE"
    val actionValue: String, // "Spotify", "ENABLE", "DISABLE", "WORK", "HOME"
    val isActive: Boolean = true
)

@Entity(tableName = "clipboard_items")
data class ClipboardItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val content: String,
    val timestamp: Long
)

@Entity(tableName = "notification_logs")
data class NotificationLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val title: String,
    val body: String,
    val packageName: String,
    val category: String, // "Social", "Work", "System", "Finance", "Other"
    val timestamp: Long,
    val processedByAi: Boolean = false,
    val importance: String = "MEDIUM", // "HIGH", "MEDIUM", "LOW"
    val summary: String? = null
)
