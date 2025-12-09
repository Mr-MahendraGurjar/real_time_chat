package com.example.real_time_chat.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.real_time_chat.data.model.MessageEntity
import com.example.real_time_chat.data.remote.ConnectionState
import com.example.real_time_chat.data.repository.ChatRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ChatViewModel(
    private val repository: ChatRepository
) : ViewModel() {

    // Helper to combine conversation data
    val conversations: StateFlow<List<MessageEntity>> = repository.getConversations()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val connectionState: StateFlow<ConnectionState> = repository.connectionState

    fun getMessages(conversationId: String): StateFlow<List<MessageEntity>> {
        return repository.getMessages(conversationId)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    }

    fun sendMessage(text: String, conversationId: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            repository.sendMessage(text, conversationId)
        }
    }

    class Factory(private val repository: ChatRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ChatViewModel::class.java)) {
                return ChatViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class")
        }
    }
}
