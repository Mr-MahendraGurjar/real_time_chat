package com.example.real_time_chat.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val senderId: String, // "me" or "bot"
    val timestamp: Long,
    val status: String = "sent", // sending, sent, failed, queued
    val conversationId: String
)

data class ChatConversation(
    val id: String,
    val name: String,
    val lastMessage: String,
    val timestamp: Long,
    val unreadCount: Int = 0
)
