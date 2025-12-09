package com.example.real_time_chat.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.real_time_chat.data.model.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC")
    fun getMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("UPDATE messages SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String)

    @Query("SELECT * FROM messages WHERE status = 'queued'")
    suspend fun getQueuedMessages(): List<MessageEntity>
    
    @Query("SELECT * FROM messages ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastMessageInternal(): MessageEntity?

    @Query("SELECT COUNT(*) FROM (SELECT * FROM messages ORDER BY timestamp DESC LIMIT 10) WHERE text = :text AND senderId = 'me'")
    suspend fun isRecentMessageFromMe(text: String): Int

    @Query("SELECT DISTINCT conversationId FROM messages")
    fun getConversationIds(): Flow<List<String>>

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLastMessage(conversationId: String): MessageEntity?
    
    @Query("SELECT * FROM messages GROUP BY conversationId ORDER BY timestamp DESC")
    fun getConversations(): Flow<List<MessageEntity>>

    @Query("DELETE FROM messages")
    suspend fun clearAll()
}
