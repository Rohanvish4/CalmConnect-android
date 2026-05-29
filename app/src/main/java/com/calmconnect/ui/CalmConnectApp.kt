package com.calmconnect.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.calmconnect.ui.screens.*

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CalmConnectApp(
    viewModel: CalmConnectViewModel
) {
    val currentUser by viewModel.currentUserSession.collectAsState()
    val activeChatRecipient by viewModel.activeChatRecipient.collectAsState()
    val context = LocalContext.current

    // Screen routing states for the bottom navigation shell.
    var activeTabRoute by rememberSaveable { mutableStateOf(Route.HOME) }
    var permissionRequestedForUser by rememberSaveable { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.updateNotificationPermissionState(granted)
        if (granted) {
            viewModel.syncFcmToken()
        }
    }

    LaunchedEffect(currentUser?.id) {
        val userId = currentUser?.id ?: return@LaunchedEffect

        // Keep backend token mapping fresh whenever a session is active.
        viewModel.syncFcmToken()

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            viewModel.updateNotificationPermissionState(true)
            return@LaunchedEffect
        }

        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED

        viewModel.updateNotificationPermissionState(granted)

        if (!granted && permissionRequestedForUser != userId) {
            permissionRequestedForUser = userId
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    if (currentUser == null) {
        WelcomeAuthScreen(
            viewModel = viewModel,
            onAuthSuccess = {
                activeTabRoute = Route.HOME
            }
        )
        return
    }

    // Active Chat focus overrides normal shell to provide distraction-free space
    if (activeChatRecipient != null) {
        ChatScreen(
            viewModel = viewModel,
            onBack = { viewModel.setActiveChat(null) }
        )
        return
    }

    BackHandler(enabled = activeTabRoute != Route.HOME) {
        activeTabRoute = Route.HOME
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .testTag("app_navigation_bar")
            ) {
                val menuItems = listOf(
                    NavigationItem(Route.HOME, "Home", Icons.Default.Spa),
                    NavigationItem(Route.DIRECTORY, "Directory", Icons.Default.Groups),
                    NavigationItem(Route.SELF_CARE, "Self-Care", Icons.Default.SelfImprovement),
                    NavigationItem(Route.SUPPORT, "Support", Icons.Default.Campaign),
                    NavigationItem(Route.PROFILE, "Profile", Icons.Default.Person)
                )

                menuItems.forEach { item ->
                    val isActive = activeTabRoute == item.route
                    NavigationBarItem(
                        selected = isActive,
                        onClick = { activeTabRoute = item.route },
                        label = { Text(item.label) },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_item_${item.route}")
                    )
                }
            }
        },
        contentWindowInsets = WindowInsets.safeDrawing,
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            Crossfade<String>(
                targetState = activeTabRoute,
                label = "Screen Crossfade"
            ) { route ->
                when (route) {
                    Route.HOME -> {
                        DashboardScreen(
                            viewModel = viewModel,
                            onNavigateToDirectory = { activeTabRoute = Route.DIRECTORY },
                            onNavigateToSelfCare = { activeTabRoute = Route.SELF_CARE },
                            onNavigateToSupport = { activeTabRoute = Route.SUPPORT },
                            onStartChat = { counsellor ->
                                viewModel.setActiveChat(counsellor)
                            }
                        )
                    }
                    Route.DIRECTORY -> {
                        DirectoryScreen(
                            viewModel = viewModel,
                            onStartChat = { user ->
                                viewModel.setActiveChat(user)
                            }
                        )
                    }
                    Route.SELF_CARE -> {
                        SelfCareFeedScreen(
                            viewModel = viewModel
                        )
                    }
                    Route.SUPPORT -> {
                        SupportSafetyScreen(viewModel = viewModel)
                    }
                    Route.PROFILE -> {
                        ProfileScreen(
                            viewModel = viewModel,
                            onLogout = {
                                activeTabRoute = Route.HOME
                            },
                            onDeleteAccount = {
                                activeTabRoute = Route.HOME
                            }
                        )
                    }
                }
            }
        }
    }
}

data class NavigationItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private object Route {
    const val HOME = "home"
    const val DIRECTORY = "directory"
    const val SELF_CARE = "selfcare"
    const val SUPPORT = "support"
    const val PROFILE = "profile"
}

