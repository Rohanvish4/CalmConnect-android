package com.calmconnect.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
fun DirectoryScreen(
    viewModel: CalmConnectViewModel,
    onStartChat: (UserEntity) -> Unit
) {
    val activeCounsellors by viewModel.activeCounsellors.collectAsState()
    val activePeers by viewModel.activePeers.collectAsState()

    val searchQuery by viewModel.counsellorSearchQuery.collectAsState()
    val selectedFilter by viewModel.counsellorSpecializationFilter.collectAsState()

    // Tab state: 0 = Specialists, 1 = Peer Helpers
    var selectedTab by remember { mutableStateOf(0) }

    val specializations = listOf("All", "Anxiety", "Mindfulness", "Burnout", "Stress", "Grief")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F9FF)) // Sleek background color
            .padding(bottom = 80.dp) // padding for navigation bar
    ) {
        // App top layout info
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Transparent)
                .padding(top = 24.dp, start = 24.dp, end = 24.dp, bottom = 12.dp)
        ) {
            Text(
                text = "Support Directory",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF001E2F)
            )
            Text(
                text = "Connect with licensed counsellors or qualified peer listeners.",
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF44474E).copy(alpha = 0.7f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Search Bar (Sleek filled UI search bar)
            TextField(
                value = searchQuery,
                onValueChange = { viewModel.setCounsellorSearchQuery(it) },
                placeholder = { Text("Search by name or specialty...", color = Color(0xFF44474E).copy(alpha = 0.6f)) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = Color(0xFF44474E)) },
                trailingIcon = if (searchQuery.isNotEmpty()) {
                    {
                        IconButton(onClick = { viewModel.setCounsellorSearchQuery("") }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search", tint = Color(0xFF44474E))
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(20.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color(0xFFE6EEF9),
                    unfocusedContainerColor = Color(0xFFE6EEF9),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                    focusedTextColor = Color(0xFF191C1E),
                    unfocusedTextColor = Color(0xFF191C1E)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("directory_search_bar")
            )
        }

        // Search category chip scrolling line (Only relevant for specialists)
        AnimatedVisibility(
            visible = selectedTab == 0,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(specializations) { spec ->
                    val isSelected = selectedFilter == spec
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.setCounsellorSpecializationFilter(spec) },
                        label = { Text(spec, fontWeight = FontWeight.SemiBold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFD1E4FF),
                            selectedLabelColor = Color(0xFF001D36),
                            containerColor = Color.White,
                            labelColor = Color(0xFF44474E)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = if (isSelected) Color(0xFF006495) else Color(0xFFC2C7CF)
                        )
                    )
                }
            }
        }

        // Connection Directory TABS (Specialists / Peers)
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = Color.Transparent,
            contentColor = Color(0xFF006495),
            modifier = Modifier.padding(horizontal = 24.dp)
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Specialists", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                icon = { Icon(Icons.Default.WorkspacePremium, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Peer Supporters", fontWeight = FontWeight.Bold, fontSize = 14.sp) },
                icon = { Icon(Icons.Default.ContactSupport, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Main List Content
        if (selectedTab == 0) {
            // COUNSELLORS LIST
            if (activeCounsellors.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Groups,
                            contentDescription = null,
                            tint = Color(0xFF006495).copy(alpha = 0.3f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No specialists found",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF191C1E).copy(alpha = 0.6f)
                        )
                        Text(
                            text = "Try adjusting your search criteria or filters.",
                            fontSize = 12.sp,
                            color = Color(0xFF44474E).copy(alpha = 0.5f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("counsellors_list")
                ) {
                    items(activeCounsellors) { counselor ->
                        CounsellorCard(
                            counselor = counselor,
                            onClickChat = { onStartChat(counselor) }
                        )
                    }
                }
            }
        } else {
            // PEERS LIST
            if (activePeers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.PeopleOutline,
                            contentDescription = null,
                            tint = Color(0xFF006495).copy(alpha = 0.3f),
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No fellow peers online",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF191C1E).copy(alpha = 0.6f)
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("peers_list")
                ) {
                    items(activePeers) { peer ->
                        PeerCard(
                            peer = peer,
                            onClickChat = { onStartChat(peer) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CounsellorCard(
    counselor: UserEntity,
    onClickChat: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(1.dp, Color(0xFFC2C7CF)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClickChat() }
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Identity initial
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(52.dp)
                        .background(
                            color = Color(0xFFD1E4FF),
                            shape = CircleShape
                        )
                ) {
                    Text(
                        text = counselor.displayName.split(" ").last().first().toString(),
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF001D36),
                        fontSize = 20.sp
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = counselor.displayName,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF001E2F),
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = "Verified Status",
                            tint = Color(0xFF006495),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Text(
                        text = counselor.specialization,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF006495)
                    )
                }

                // Availability light
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(
                            color = if (counselor.isAvailable) Color(0xFF4CAF50) else Color(0xFF9E9E9E),
                            shape = CircleShape
                        )
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Professional Qualifications context fields
            Text(
                text = "${counselor.qualifications}  •  ${counselor.experience} practice",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF44474E).copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = counselor.bio,
                fontSize = 13.sp,
                color = Color(0xFF44474E).copy(alpha = 0.7f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 17.sp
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
                        contentDescription = "Rating star",
                        tint = Color(0xFFFFB300),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${counselor.rating}  •  ${counselor.consultationCount} chats",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF191C1E)
                    )
                }

                Button(
                    onClick = onClickChat,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF006495),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Forum,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Chat Now", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PeerCard(
    peer: UserEntity,
    onClickChat: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),
        border = BorderStroke(1.dp, Color(0xFFDDE3EA)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClickChat() }
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        color = Color(0xFFD1E4FF),
                        shape = CircleShape
                    )
            ) {
                Text(
                    text = peer.displayName.first().toString().uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF001D36),
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = peer.displayName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFF001E2F)
                )
                Text(
                    text = peer.bio.ifBlank { "Supportive peer ready to listen and share calming thoughts." },
                    fontSize = 12.sp,
                    color = Color(0xFF44474E).copy(alpha = 0.7f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(onClick = onClickChat) {
                Icon(
                    imageVector = Icons.Default.Send,
                    contentDescription = "Message Peer",
                    tint = Color(0xFF006495),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
