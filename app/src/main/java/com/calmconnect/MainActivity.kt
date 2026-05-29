package com.calmconnect

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.calmconnect.data.CalmConnectRepository
import com.calmconnect.network.FcmTokenStore
import com.calmconnect.ui.CalmConnectApp
import com.calmconnect.ui.CalmConnectViewModel
import com.calmconnect.ui.theme.MyApplicationTheme
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Initialize Firebase Analytics
        FirebaseAnalytics.getInstance(this)

        // Cache current device token early, even before authentication.
        FirebaseMessaging.getInstance().token
            .addOnSuccessListener { token -> FcmTokenStore.saveToken(this, token) }

        // Build repository and ViewModel
        val repository = CalmConnectRepository(lifecycleScope)
        val viewModel = ViewModelProvider(
            this, CalmConnectViewModel.Factory(application, repository)
        )[CalmConnectViewModel::class.java]

        setContent {
            MyApplicationTheme {
                CalmConnectApp(viewModel = viewModel)
            }
        }
    }
}
