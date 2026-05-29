package com.calmconnect.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmconnect.ui.CalmConnectViewModel
import com.calmconnect.data.UserEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: CalmConnectViewModel,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val currentUser by viewModel.currentUserSession.collectAsState()
    val webSocketUrl by viewModel.webSocketUrlInput.collectAsState()
    val webSocketsEnabled by viewModel.webSocketsEnabledInput.collectAsState()
    val notificationsEnabled by viewModel.notificationsEnabledInput.collectAsState()
    val webSocketConnected by viewModel.webSocketConnected.collectAsState()

    LaunchedEffect(Unit) { viewModel.refreshWebSocketConnectionStatus() }

    var isEditMode by remember { mutableStateOf(false) }
    var editDisplayName by remember { varNameName(currentUser) }
    var editBio by remember { varBioBio(currentUser) }
    var editAvailable by remember { varAvailAvail(currentUser) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    if (currentUser == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No user session active.")
        }
        return
    }
    val user = currentUser!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 80.dp)
    ) {
        // Profile Hero
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
                .padding(vertical = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(88.dp)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), CircleShape)
                ) {
                    Text(
                        text = user.displayName.split(" ").last().first().toString(),
                        fontSize = 36.sp, fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(user.displayName, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    if (user.role == "COUNSELLOR" && user.isVerified) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Default.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    text = if (user.role == "COUNSELLOR") "Support Specialist  •  Counsellor" else "CalmConnect Peer Member",
                    fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        Column(modifier = Modifier.padding(24.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Profile Settings", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                if (!isEditMode) {
                    OutlinedButton(
                        onClick = { editDisplayName = user.displayName; editBio = user.bio; editAvailable = user.isAvailable; isEditMode = true },
                        shape = RoundedCornerShape(12.dp), modifier = Modifier.height(36.dp).testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(targetState = isEditMode, label = "Form Flip") { editing ->
                if (editing) {
                    Card(shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            OutlinedTextField(value = editDisplayName, onValueChange = { editDisplayName = it },
                                label = { Text("Display Name") }, singleLine = true, shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth().testTag("edit_display_name"))
                            OutlinedTextField(value = editBio, onValueChange = { editBio = it },
                                label = { Text("Short Bio / Motto") }, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth())
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Available for Live Chat Support", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                    Text("Other users can see when you're online.", fontSize = 11.sp, color = Color.Gray)
                                }
                                Switch(checked = editAvailable, onCheckedChange = { editAvailable = it }, modifier = Modifier.testTag("edit_availability_switch"))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(
                                    onClick = {
                                        if (editDisplayName.isNotBlank()) {
                                            viewModel.handleUpdateProfile(user.copy(displayName = editDisplayName, bio = editBio, isAvailable = editAvailable))
                                            isEditMode = false
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("save_profile_button")
                                ) { Text("Save Changes", fontWeight = FontWeight.Bold) }
                                OutlinedButton(onClick = { isEditMode = false }, modifier = Modifier.weight(1f)) { Text("Cancel") }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        if (user.bio.isNotBlank()) {
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("About Me", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(user.bio, fontSize = 13.sp, lineHeight = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        if (user.role == "COUNSELLOR") {
                            Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.School, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Professional Credentials", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    DetailGridItem("Specialization", user.specialization)
                                    DetailGridItem("Qualifications", user.qualifications)
                                    DetailGridItem("Experience", user.experience)
                                    DetailGridItem("Verification",
                                        if (user.isVerified) "Verified Professional Specialist" else "Pending Verification Screening",
                                        if (user.isVerified) Color(0xFF4CAF50) else Color(0xFFFF9800))
                                }
                            }
                        }

                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AdminPanelSettings, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Account Information", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                DetailGridItem("Email Address", user.email)
                                DetailGridItem("User ID", user.id.take(16) + "...")
                                DetailGridItem("Session Status", "Secure - Firebase Auth", Color(0xFF4CAF50))
                            }
                        }

                        // Cloud & Notifications Card
                        Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Sync, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Cloud & Notifications", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.primary)
                                }
                                Spacer(modifier = Modifier.height(12.dp))

                                // Firebase Status
                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(8.dp).background(Color(0xFF4CAF50), CircleShape))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column {
                                        Text("Firebase Cloud", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("Firestore + Auth + FCM connected", fontSize = 10.sp, color = Color.Gray)
                                    }
                                }

                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                Spacer(modifier = Modifier.height(12.dp))

                                // WebSocket (Optional)
                                Text("Optional WebSocket URL (Advanced)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Text("Connect a custom WebSocket server for additional real-time features.", fontSize = 10.sp, color = Color.Gray, modifier = Modifier.padding(vertical = 2.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                OutlinedTextField(
                                    value = webSocketUrl,
                                    onValueChange = { viewModel.updateWebSocketUrl(it) },
                                    placeholder = { Text("wss://your-server.com/ws") },
                                    singleLine = true,
                                    textStyle = androidx.compose.ui.text.TextStyle(fontSize = 12.sp),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("websocket_url_input"),
                                    leadingIcon = { Icon(Icons.Default.Settings, null, modifier = Modifier.size(16.dp)) }
                                )
                                Spacer(modifier = Modifier.height(12.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Enable WebSocket", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(modifier = Modifier.size(8.dp).background(if (webSocketConnected) Color(0xFF4CAF50) else Color(0xFFF44336), CircleShape))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(if (webSocketConnected) "Connected" else "Disconnected", fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                                color = if (webSocketConnected) Color(0xFF4CAF50) else Color(0xFFF44336))
                                        }
                                    }
                                    Switch(checked = webSocketsEnabled, onCheckedChange = { viewModel.toggleWebSockets(it) }, modifier = Modifier.testTag("websockets_enable_switch"))
                                }

                                if (webSocketsEnabled) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Button(
                                        onClick = { viewModel.forceReconnectWebSocket() },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.primary),
                                        modifier = Modifier.fillMaxWidth().height(32.dp).testTag("reconnect_ws_button")
                                    ) {
                                        Icon(Icons.Default.Refresh, null, modifier = Modifier.size(12.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reconnect", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))
                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("Push Notifications", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        Text("Receive alerts for new messages and updates.", fontSize = 10.sp, color = Color.Gray)
                                    }
                                    Switch(checked = notificationsEnabled, onCheckedChange = { viewModel.toggleNotifications(it) }, modifier = Modifier.testTag("notifications_enable_switch"))
                                }

                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = { viewModel.triggerTestNotification() },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f), contentColor = MaterialTheme.colorScheme.secondary),
                                    modifier = Modifier.fillMaxWidth().height(36.dp).testTag("test_notify_button")
                                ) {
                                    Icon(Icons.Default.NotificationsActive, null, modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Test Push Notification", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { viewModel.handleLogout(onLogout) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurfaceVariant),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("logout_button")
                ) {
                    Icon(Icons.Default.Logout, "Log Out")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Securely Sign Out", fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = { showDeleteAccountDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.errorContainer, contentColor = MaterialTheme.colorScheme.onErrorContainer),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_account_button")
                ) {
                    Icon(Icons.Default.DeleteForever, "Delete Account")
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Permanently Delete Account", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showDeleteAccountDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAccountDialog = false },
            title = { Text("Delete Account Permanently") },
            text = { Text("Are you absolutely sure? All your data, chats, and profile information will be permanently deleted from CalmConnect and cannot be recovered.") },
            confirmButton = {
                TextButton(onClick = { showDeleteAccountDialog = false; viewModel.handleDeleteAccount(onDeleteAccount) }, modifier = Modifier.testTag("confirm_delete_account_button")) {
                    Text("Delete Forever", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = { TextButton(onClick = { showDeleteAccountDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun DetailGridItem(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Column(modifier = Modifier.padding(vertical = 6.dp)) {
        Text(label, fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.SemiBold)
        Text(value, fontSize = 13.sp, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

private fun varNameName(user: UserEntity?) = mutableStateOf(user?.displayName ?: "")
private fun varBioBio(user: UserEntity?) = mutableStateOf(user?.bio ?: "")
private fun varAvailAvail(user: UserEntity?) = mutableStateOf(user?.isAvailable ?: true)
