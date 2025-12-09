package com.example.real_time_chat.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.example.real_time_chat.data.model.MessageEntity
import com.example.real_time_chat.data.remote.ConnectionState
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatListScreen(
    viewModel: ChatViewModel,
    navController: NavController
) {
    val conversations by viewModel.conversations.collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chats") },
                actions = {
                    ConnectionStatusIndicator(connectionState)
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            if (connectionState is ConnectionState.Error) {
                val errorMsg = (connectionState as ConnectionState.Error).message
                Surface(color = MaterialTheme.colorScheme.errorContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Connection Error: $errorMsg",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(8.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            
            if (conversations.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No conversations yet.")
                }
            } else {
                LazyColumn {
                    items(conversations) { message ->
                        ConversationItem(
                            message = message,
                            onClick = {
                                navController.navigate("chat/${message.conversationId}")
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConversationItem(message: MessageEntity, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .background(Color.Gray),
            contentAlignment = Alignment.Center
        ) {
            Text(message.conversationId.take(1).uppercase(), color = Color.White)
        }
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Bot (${message.conversationId})", // Simplified naming
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Text(
                text = message.text,
                maxLines = 1,
                color = Color.Gray
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    viewModel: ChatViewModel,
    navController: NavController,
    conversationId: String
) {
    val messages by viewModel.getMessages(conversationId).collectAsState()
    val connectionState by viewModel.connectionState.collectAsState()
    var inputText by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Chat: $conversationId") },
                navigationIcon = {
                    TextButton(onClick = { navController.popBackStack() }) {
                        Text("< Back")
                    }
                },
                actions = {
                   ConnectionStatusIndicator(connectionState)
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                reverseLayout = true // Show latest at bottom (need to reverse list or order)
            ) {
                // messages are ordered ASC from DB. For reverseLayout=true, we want DESC. 
                // But typically chat is bottom-up.
                // Let's stick to standard top-down list with `scrollToBottom` or 
                // simply reverse the list here for `reverseLayout=true`.
                // Our DAO returns ASC (oldest first).
                // So for standard LazyColumn, we scroll to end.
                // For reverseLayout, we need newest first.
                // Let's use standard layout and `LaunchedEffect` to scroll, 
                // OR just invert the list logic visually.
                
                // Let's actually use `reverseLayout = false` and standard list, simpler for logic check.
                items(messages) { msg ->
                    MessageBubble(msg)
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
            
            // Input Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Type a message...") }
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendMessage(inputText, conversationId)
                            inputText = ""
                        }
                    },
                    enabled = inputText.isNotBlank()
                ) {
                    Text("Send")
                }
            }
        }
    }
}

@Composable
fun MessageBubble(message: MessageEntity) {
    val isMe = message.senderId == "me"
    val align = if (isMe) Alignment.End else Alignment.Start
    val color = if (isMe) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = align
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = color,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                Text(message.text)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 10.sp
                    )
                    if (isMe) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = when(message.status) {
                                "sending" -> "..."
                                "sent" -> "✓"
                                "queued" -> "🕒"
                                else -> ""
                            },
                             fontSize = 10.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ConnectionStatusIndicator(state: ConnectionState) {
    val color = when(state) {
        is ConnectionState.Connected -> Color.Green
        is ConnectionState.Disconnected -> Color.Red
        is ConnectionState.Error -> Color.Yellow
    }
    
    Surface(
        shape = CircleShape,
        color = color,
        modifier = Modifier.size(12.dp).padding(4.dp)
    ) {}
}
