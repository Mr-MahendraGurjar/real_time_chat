package com.example.real_time_chat

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.real_time_chat.data.local.AppDatabase
import com.example.real_time_chat.data.remote.SocketClient
import com.example.real_time_chat.data.repository.ChatRepository
import com.example.real_time_chat.ui.ChatListScreen
import com.example.real_time_chat.ui.ChatDetailScreen
import com.example.real_time_chat.ui.ChatViewModel
import com.example.real_time_chat.ui.theme.Real_time_chatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        val db = AppDatabase.getDatabase(this)
        val socketClient = SocketClient()
        val networkObserver = com.example.real_time_chat.data.remote.NetworkConnectivityObserver(this)
        val repository = ChatRepository(db.messageDao(), socketClient, networkObserver)
        val viewModelFactory = ChatViewModel.Factory(repository)
        val viewModel = ViewModelProvider(this, viewModelFactory)[ChatViewModel::class.java]

        setContent {
            Real_time_chatTheme {
                val navController = rememberNavController()
                NavHost(navController = navController, startDestination = "list") {
                    composable("list") {
                        ChatListScreen(viewModel, navController)
                    }
                    composable("chat/{chatId}") { backStackEntry ->
                        val chatId = backStackEntry.arguments?.getString("chatId") ?: "bot_1"
                        ChatDetailScreen(viewModel, navController, chatId)
                    }
                }
            }
        }
    }
}