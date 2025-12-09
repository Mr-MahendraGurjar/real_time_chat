package com.example.real_time_chat.data.repository

import android.util.Log
import com.example.real_time_chat.data.local.MessageDao
import com.example.real_time_chat.data.model.MessageEntity
import com.example.real_time_chat.data.remote.ConnectionState
import com.example.real_time_chat.data.remote.NetworkConnectivityObserver
import com.example.real_time_chat.data.remote.SocketClient
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.collectLatest

class ChatRepository(
    private val messageDao: MessageDao,
    private val socketClient: SocketClient,
    private val networkObserver: NetworkConnectivityObserver
) {
    private val exceptionHandler = CoroutineExceptionHandler { _, throwable ->
        Log.e("ChatRepository", "Coroutine exception: ${throwable.localizedMessage}")
    }
    private val scope = CoroutineScope(Dispatchers.IO + exceptionHandler)

    init {
        // Clear old sessions on init
        scope.launch {
            messageDao.clearAll() 
            // Seed a default conversation
            val welcomeMsg = MessageEntity(
                text = "Welcome to PieSocket Chat! I will echo your messages.",
                senderId = "bot",
                timestamp = System.currentTimeMillis(),
                status = "received",
                conversationId = "bot_1"
            )
            messageDao.insertMessage(welcomeMsg)
            socketClient.connect()
        }

        // Listen for network changes
        scope.launch {
            networkObserver.observe().collectLatest { isConnected ->
                 if (isConnected) {
                     Log.d("ChatRepository", "Network available, connecting socket...")
                     socketClient.connect()
                 }
            }
        }

        // Listen for incoming messages
        scope.launch {
            socketClient.messages.collectLatest { text ->
                if (text != null) {
                    saveIncomingMessage(text)
                }
            }
        }

        // Listen for connection -> retry queued
        scope.launch {
            socketClient.connectionState.collectLatest { state ->
                if (state is ConnectionState.Connected) {
                    retryQueuedMessages()
                } else if (state is ConnectionState.Error) {
                    // Wait and retry
                    kotlinx.coroutines.delay(5000)
                    socketClient.connect()
                }
            }
        }
    }

    val conversationIds = messageDao.getConversationIds()
    val connectionState = socketClient.connectionState

    fun getConversations() = messageDao.getConversations()
    fun getMessages(conversationId: String) = messageDao.getMessages(conversationId)

    suspend fun sendMessage(text: String, conversationId: String) {
        withContext(Dispatchers.IO) {
            try {
                val timestamp = System.currentTimeMillis()
                val message = MessageEntity(
                    text = text,
                    senderId = "me",
                    timestamp = timestamp,
                    status = "sending",
                    conversationId = conversationId
                )
                messageDao.insertMessage(message)
                
                // Fetch the ID of the inserted message
                val insertedMessage = messageDao.getLastMessageInternal() 
                
                if (insertedMessage != null) {
                    // Ensure socket is not null/error before sending
                    val success = try {
                        socketClient.sendMessage(text)
                    } catch (e: Exception) {
                        Log.e("ChatRepository", "Socket send failed: ${e.message}")
                        false
                    }

                    if (success) {
                        messageDao.updateStatus(insertedMessage.id, "sent")
                    } else {
                        messageDao.updateStatus(insertedMessage.id, "queued")
                    }
                }
            } catch (e: Exception) {
                 Log.e("ChatRepository", "sendMessage failed: ${e.message}")
            }
        }
    }

    private suspend fun retryQueuedMessages() {
        withContext(Dispatchers.IO) {
            val queued = messageDao.getQueuedMessages()
            Log.d("ChatRepository", "Retrying ${queued.size} queued messages")
            queued.forEach { message ->
                try {
                    Log.d("ChatRepository", "Retrying message ID: ${message.id}")
                    val success = socketClient.sendMessage(message.text)
                    if (success) {
                        Log.d("ChatRepository", "Message ID: ${message.id} sent successfully")
                        messageDao.updateStatus(message.id, "sent")
                    } else {
                        Log.e("ChatRepository", "Message ID: ${message.id} failed to resend")
                    }
                } catch (e: Exception) {
                    Log.e("ChatRepository", "Exception retrying message ID: ${message.id}: ${e.message}")
                }
            }
        }
    }

    private suspend fun saveIncomingMessage(text: String) {
        // specific to Echo bot: duplicate check
        // Check if we sent this message recently (in the last 10 messages)
        val duplicateCount = messageDao.isRecentMessageFromMe(text)
        if (duplicateCount > 0) {
            Log.d("ChatRepository", "Ignored echo message (batch safe): $text")
            return
        }

        val message = MessageEntity(
            text = text,
            senderId = "bot", 
            timestamp = System.currentTimeMillis(),
            status = "received",
            conversationId = "bot_1" // Single chat persistence for now or dynamic
        )
        messageDao.insertMessage(message)
    }
}
