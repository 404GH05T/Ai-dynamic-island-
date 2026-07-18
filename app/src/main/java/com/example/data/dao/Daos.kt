package com.example.data.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConversation(conv: ChatConversation)

    @Query("SELECT * FROM chat_conversations ORDER BY timestamp DESC")
    fun getConversations(): Flow<List<ChatConversation>>

    @Query("DELETE FROM chat_conversations WHERE id = :id")
    suspend fun deleteConversation(id: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: ChatMessage)

    @Query("SELECT * FROM chat_messages WHERE conversationId = :convId ORDER BY timestamp ASC")
    fun getMessagesForConversation(convId: String): Flow<List<ChatMessage>>

    @Query("DELETE FROM chat_messages WHERE conversationId = :convId")
    suspend fun clearMessagesForConversation(convId: String)
}

@Dao
interface AutomationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: AutomationRule)

    @Query("SELECT * FROM automation_rules ORDER BY id DESC")
    fun getRules(): Flow<List<AutomationRule>>

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteRule(id: Int)

    @Query("UPDATE automation_rules SET isActive = :isActive WHERE id = :id")
    suspend fun updateRuleActiveState(id: Int, isActive: Boolean)
}

@Dao
interface ClipboardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClipboard(item: ClipboardItem)

    @Query("SELECT * FROM clipboard_items ORDER BY timestamp DESC LIMIT 50")
    fun getClipboardHistory(): Flow<List<ClipboardItem>>

    @Query("DELETE FROM clipboard_items")
    suspend fun clearClipboardHistory()
}

@Dao
interface NotificationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: NotificationLog)

    @Query("SELECT * FROM notification_logs ORDER BY timestamp DESC")
    fun getLogs(): Flow<List<NotificationLog>>

    @Update
    suspend fun updateLog(log: NotificationLog)

    @Query("DELETE FROM notification_logs")
    suspend fun clearLogs()
}
