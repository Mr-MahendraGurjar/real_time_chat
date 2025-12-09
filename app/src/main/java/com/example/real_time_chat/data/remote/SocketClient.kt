package com.example.real_time_chat.data.remote

import android.util.Log
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SocketClient {
    private val client = OkHttpClient()
    private var webSocket: WebSocket? = null
    
    // Using PieSocket channel provided by user
    private val socketUrl = "wss://s15513.nyc1.piesocket.com/v3/1?api_key=whjX1lMZ75KZCzTVJPjfYTf4a6Ro3tCwNXKg9YMM&notify_self=1"

    private val _connectionState = MutableStateFlow<ConnectionState>(ConnectionState.Disconnected)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _messages = MutableStateFlow<String?>(null)
    val messages: StateFlow<String?> = _messages.asStateFlow()

    fun connect() {
        if (_connectionState.value is ConnectionState.Connected) return

        try {
            val request = Request.Builder().url(socketUrl).build()
            webSocket = client.newWebSocket(request, object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    Log.d("SocketClient", "Connected")
                    _connectionState.value = ConnectionState.Connected
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    Log.d("SocketClient", "Message received: $text")
                    _messages.value = text
                }

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    Log.d("SocketClient", "Closing: $reason")
                    _connectionState.value = ConnectionState.Disconnected
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    Log.e("SocketClient", "Error: ${t.message}")
                    _connectionState.value = ConnectionState.Error(t.message ?: "Unknown error")
                    // Simple retry after 5 seconds
                    try {
                        Thread.sleep(5000) 
                        _connectionState.value = ConnectionState.Disconnected
                    } catch (e: Exception) {
                        Log.e("SocketClient", "Retry sleep interrupted")
                    }
                }
            })
        } catch (e: Exception) {
             Log.e("SocketClient", "Connect failed: ${e.message}")
             _connectionState.value = ConnectionState.Error(e.message ?: "Connect Error")
        }
    }

    fun sendMessage(text: String): Boolean {
        return webSocket?.send(text) == true
    }

    fun disconnect() {
        webSocket?.close(1000, "App closed")
        webSocket = null
        _connectionState.value = ConnectionState.Disconnected
    }
}

sealed class ConnectionState {
    object Connected : ConnectionState()
    object Disconnected : ConnectionState()
    data class Error(val message: String) : ConnectionState()
}
