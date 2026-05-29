package com.calmconnect.network

import android.content.Context
import android.util.Log
import okhttp3.*
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class NetworkManager private constructor(private val context: Context) {

    companion object {
        private const val TAG = "CalmConnectNetwork"

        @Volatile
        private var INSTANCE: NetworkManager? = null

        fun getInstance(context: Context): NetworkManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: NetworkManager(context.applicationContext).also { INSTANCE = it }
            }
        }
    }

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build()

    var webSocketUrl: String = ""
    var isWebSocketsEnabled: Boolean = false
    var areNotificationsEnabled: Boolean = true

    private var webSocket: WebSocket? = null
    var isConnectedToWebSocket = false
        private set

    private var onMessageCallback: ((senderId: String, recipientId: String, content: String) -> Unit)? = null

    fun registerMessageCallback(callback: (String, String, String) -> Unit) {
        onMessageCallback = callback
    }

    fun connect() {
        if (!isWebSocketsEnabled || webSocketUrl.isBlank()) return
        disconnect()
        val request = Request.Builder().url(webSocketUrl).build()
        webSocket = client.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(ws: WebSocket, response: Response) {
                isConnectedToWebSocket = true
                Log.d(TAG, "WebSocket connected")
            }

            override fun onMessage(ws: WebSocket, text: String) {
                try {
                    val json = JSONObject(text)
                    if (json.has("content") && json.has("senderId")) {
                        val senderId = json.getString("senderId")
                        val recipientId = json.optString("recipientId", "")
                        val content = json.getString("content")
                        onMessageCallback?.invoke(senderId, recipientId, content)
                        if (areNotificationsEnabled) {
                            AppNotificationHelper.showNotification(context, "New Message", "$senderId: $content")
                        }
                    }
                } catch (e: Exception) {
                    Log.w(TAG, "WebSocket message parse error: ${e.message}")
                }
            }

            override fun onClosed(ws: WebSocket, code: Int, reason: String) { isConnectedToWebSocket = false }
            override fun onFailure(ws: WebSocket, t: Throwable, response: Response?) { isConnectedToWebSocket = false }
        })
    }

    fun sendLiveMessage(senderId: String, recipientId: String, content: String): Boolean {
        val socket = webSocket ?: return false
        if (!isConnectedToWebSocket) return false
        return try {
            socket.send(JSONObject().apply {
                put("senderId", senderId); put("recipientId", recipientId)
                put("content", content); put("timestamp", System.currentTimeMillis())
            }.toString())
            true
        } catch (e: Exception) { false }
    }

    fun disconnect() {
        try { webSocket?.close(1000, "Closing"); webSocket = null; isConnectedToWebSocket = false }
        catch (e: Exception) { Log.e(TAG, "Disconnect error: ${e.message}") }
    }
}
