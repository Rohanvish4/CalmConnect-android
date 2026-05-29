package com.calmconnect.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmconnect.ui.CalmConnectViewModel
import com.calmconnect.data.UserEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: CalmConnectViewModel,
    onNavigateToDirectory: () -> Unit,
    onNavigateToSelfCare: () -> Unit,
    onNavigateToSupport: () -> Unit,
    onStartChat: (UserEntity) -> Unit
) {
    val currentUser by viewModel.currentUserSession.collectAsState()
    val verifiedCounsellors by viewModel.activeCounsellors.collectAsState()
    val availableTips by viewModel.filteredTips.collectAsState()

    // Dashboard Interactive states
    var selectedMood by remember { mutableStateOf<String?>(null) }
    var journalLogged by remember { mutableStateOf(false) }

    val dailyTip = remember(availableTips) {
        if (availableTips.isNotEmpty()) availableTips.first() else null
    }

    // App theme-sync design variables
    val scheme = MaterialTheme.colorScheme
    val textPrimary = scheme.onBackground
    val textSecondary = scheme.onSurfaceVariant
    val cardBorderColor = scheme.outlineVariant
    val softSurface = scheme.surface
    val softPrimaryContainer = scheme.primaryContainer
    val softSecondaryContainer = scheme.secondaryContainer
    val softTertiaryContainer = scheme.tertiaryContainer

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        scheme.primaryContainer.copy(alpha = 0.18f),
                        scheme.background
                    )
                )
            )
            .padding(bottom = 96.dp) // Optimized padding spacing for lower structural navbar
    ) {

        // Sleek Premium Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 28.dp, start = 24.dp, end = 24.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "CalmConnect",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = textPrimary,
                    letterSpacing = (-0.5).sp
                )
                Text(
                    text = "Welcome back, ${currentUser?.displayName ?: "Friend"}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = textSecondary.copy(alpha = 0.85f)
                )
            }

            // High Definition Minimalist Profile Avatar
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(52.dp)
                    .background(color = softPrimaryContainer, shape = CircleShape)
                    .border(2.5.dp, scheme.surface, CircleShape)
            ) {
                Text(
                    text = (currentUser?.displayName ?: "S").first().toString().uppercase(),
                    color = scheme.onPrimaryContainer,
                    fontWeight = FontWeight.Black,
                    fontSize = 20.sp
                )
            }
        }

        // Modern Search Bar Container Module
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(color = softSurface)
                .border(BorderStroke(1.dp, cardBorderColor), RoundedCornerShape(20.dp))
                .clickable { onNavigateToDirectory() }
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Search input",
                    tint = textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = "Search professional specialists or quick tips...",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = textSecondary.copy(alpha = 0.6f)
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Quick Action Features Navigation Grid Matrix
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Feature Item Builder Lambda Component
            val featureItems = listOf(
                Triple("CHAT", Icons.Default.Forum, softPrimaryContainer) to onNavigateToDirectory,
                Triple("GUIDES", Icons.AutoMirrored.Filled.MenuBook, softSecondaryContainer) to onNavigateToSelfCare,
                Triple("CRISIS", Icons.Default.Campaign, scheme.errorContainer) to onNavigateToSupport,
                Triple("TIPS", Icons.Default.SelfImprovement, softTertiaryContainer) to onNavigateToSelfCare
            )

            featureItems.forEach { (meta, action) ->
                val (label, icon, bgAccent) = meta
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { action() }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(60.dp)
                            .background(color = bgAccent, shape = RoundedCornerShape(18.dp))
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = textSecondary,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Section: Featured Specialist View Card Configuration
        if (verifiedCounsellors.isNotEmpty()) {
            val topCounsellor = verifiedCounsellors.first()
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)) {
                Text(
                    text = "Featured Specialist",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = textPrimary,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = softPrimaryContainer),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(22.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .background(scheme.surface.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = "VERIFIED PROFESSIONAL",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = scheme.onPrimaryContainer,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = topCounsellor.displayName,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${topCounsellor.specialization} • ${topCounsellor.experience} practice",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = scheme.secondary
                                )
                            }

                            // Squared Premium Geometric Soft Avatar
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(68.dp)
                                    .background(
                                        brush = Brush.linearGradient(
                                            colors = listOf(scheme.surfaceVariant, scheme.outline)
                                        ),
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .border(2.5.dp, scheme.surface, RoundedCornerShape(18.dp))
                            ) {
                                Text(
                                    text = topCounsellor.displayName.split(" ").last().first().toString(),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 24.sp,
                                    color = scheme.onSurface
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = { onStartChat(topCounsellor) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = scheme.primary,
                                    contentColor = scheme.onPrimary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                            ) {
                                Text(
                                    text = "Book Session",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }

                            var isSaved by remember { mutableStateOf(false) }
                            IconButton(
                                onClick = { isSaved = !isSaved },
                                modifier = Modifier
                                    .size(50.dp)
                                    .background(
                                        color = scheme.surface.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Save professional standard handler",
                                    tint = if (isSaved) scheme.error else scheme.onPrimaryContainer,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: Daily Self-Care Interactive Tip Content Cards
        dailyTip?.let { tip ->
            Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
                Text(
                    text = "Daily Self-Care Tip",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 19.sp,
                    color = textPrimary,
                    modifier = Modifier.padding(bottom = 14.dp)
                )

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = softSurface),
                    border = BorderStroke(1.dp, cardBorderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToSelfCare() }
                        .testTag("featured_tip_card")
                ) {
                    Row(
                        modifier = Modifier
                            .padding(18.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Light bulb decorative status module container
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(52.dp)
                                .background(color = scheme.surfaceVariant.copy(alpha = 0.35f), shape = RoundedCornerShape(14.dp))
                                .border(1.dp, cardBorderColor, RoundedCornerShape(14.dp))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = null,
                                tint = scheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DAILY TIP • ${tip.category.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black,
                                color = textSecondary.copy(alpha = 0.7f),
                                letterSpacing = 0.8.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tip.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                            Text(
                                text = tip.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Like interactive component badge layout
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(scheme.surfaceVariant.copy(alpha = 0.35f))
                                .clickable { viewModel.handleToggleLikeTip(tip.id) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (tip.likedByUser) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                contentDescription = "Like verification controller",
                                tint = if (tip.likedByUser) scheme.error else scheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tip.likeCount.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = textPrimary
                            )
                        }
                    }
                }
            }
        }

        // Section: Mood Check-In Adaptive Panel Tracker
        Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 14.dp)) {
            Text(
                text = "Check In",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = textPrimary,
                modifier = Modifier.padding(bottom = 14.dp)
            )

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = softSurface),
                border = BorderStroke(1.dp, cardBorderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("mood_tracker_card")
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = "How is your mind feeling right now?",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = textPrimary
                    )
                    Spacer(modifier = Modifier.height(18.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val moods = listOf(
                            "🌱" to "Peaceful",
                            "💭" to "Anxious",
                            "🌀" to "Overwhelmed",
                            "🌧️" to "Down",
                            "☀️" to "Balanced"
                        )

                        moods.forEach { (emoji, label) ->
                            val isSelected = selectedMood == label
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 2.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) softPrimaryContainer else Color.Transparent
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (isSelected) scheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedMood = label
                                        journalLogged = true
                                    }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                            ) {
                                Text(text = emoji, fontSize = 30.sp)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) scheme.onPrimaryContainer else textSecondary.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    // Log Notification Feedback Block
                    AnimatedVisibility(
                        visible = journalLogged,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column(modifier = Modifier.padding(top = 18.dp)) {
                            Text(
                                text = "Logged: You marked your mood as '$selectedMood'. Take a 5-minute breathing break in the Support tab to align your thoughts.",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = scheme.onPrimaryContainer,
                                modifier = Modifier
                                    .background(
                                        color = softPrimaryContainer.copy(alpha = 0.45f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .padding(14.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section: Carousel Horizontal Selector for Alternative Specialists
        if (verifiedCounsellors.size > 1) {
            Column(modifier = Modifier.padding(top = 14.dp, bottom = 12.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Verified peers & counsellors",
                        fontWeight = FontWeight.ExtraBold,
                            style = MaterialTheme.typography.titleMedium,
                        color = textPrimary
                    )

                    TextButton(onClick = onNavigateToDirectory) {
                        Text(
                            text = "See All",
                            fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                                color = scheme.primary
                        )
                    }
                }

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("featured_counsellors_row")
                ) {
                    items(verifiedCounsellors.drop(1)) { counsellor ->
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            onClick = { onStartChat(counsellor) },
                            colors = CardDefaults.cardColors(containerColor = softSurface),
                            border = BorderStroke(1.dp, cardBorderColor),
                            modifier = Modifier.width(270.dp)
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(46.dp)
                                            .background(color = softPrimaryContainer, shape = CircleShape)
                                    ) {
                                        Text(
                                            text = counsellor.displayName.split(" ").last().first().toString(),
                                            fontWeight = FontWeight.Black,
                                            color = scheme.onPrimaryContainer,
                                            fontSize = 18.sp
                                        )
                                    }

                                    Spacer(modifier = Modifier.width(14.dp))

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = counsellor.displayName,
                                                fontWeight = FontWeight.Bold,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                color = textPrimary
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                imageVector = Icons.Default.Verified,
                                                contentDescription = "Verified Status",
                                                tint = scheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }

                                        Text(
                                            text = counsellor.specialization,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = scheme.primary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = counsellor.bio,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = textSecondary.copy(alpha = 0.85f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Spacer(modifier = Modifier.height(16.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            tint = scheme.tertiary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${counsellor.rating} (${counsellor.consultationCount})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = textPrimary
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .background(color = softPrimaryContainer, shape = CircleShape)
                                            .clickable { onStartChat(counsellor) }
                                            .padding(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                                contentDescription = null,
                                                tint = scheme.onPrimaryContainer,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = "Chat",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = scheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}