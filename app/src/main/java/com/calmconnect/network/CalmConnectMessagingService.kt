package com.calmconnect.network

import android.util.Log
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class CalmConnectMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        Log.d("FCM", "New FCM token: $token")
        FcmTokenStore.saveToken(applicationContext, token)

        val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .set(mapOf("fcmToken" to token), SetOptions.merge())
            .addOnFailureListener { e -> Log.w("FCM", "Failed to sync token: ${e.message}") }
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val title = remoteMessage.notification?.title ?: remoteMessage.data["title"] ?: "CalmConnect"
        val body = remoteMessage.notification?.body ?: remoteMessage.data["body"] ?: ""
        if (body.isNotEmpty()) {
            AppNotificationHelper.showNotification(applicationContext, title, body)
        }
    }
}
