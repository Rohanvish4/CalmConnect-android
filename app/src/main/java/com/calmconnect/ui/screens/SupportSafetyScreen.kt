package com.calmconnect.ui.screens

import androidx.compose.animation.*
import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.calmconnect.data.HotlineEntity
import com.calmconnect.ui.CalmConnectViewModel
import kotlinx.coroutines.delay
import kotlin.collections.emptyList

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportSafetyScreen(
    viewModel: CalmConnectViewModel? = null
) {
    // Grounding breathing trainer states
    var breathStage by remember { mutableStateOf("Ready") }
    var countdown by remember { mutableStateOf(4) }
    var isBreathingActive by remember { mutableStateOf(false) }

    val currentUser by viewModel?.currentUserSession?.collectAsState() ?: remember { mutableStateOf(null) }
    val uiState by viewModel?.uiState?.collectAsState() ?: remember { mutableStateOf(CalmConnectViewModel.UiState()) }
    val hotlines = uiState.hotlines
    val isLoadingHotlines = uiState.isLoading
    val showAddDialog = uiState.showAddDialog

    // Check if user is authorized to add/delete hotlines
    val canManageHotlines = currentUser?.role == "ADMIN" || currentUser?.role == "COUNSELLOR"

    // Breathing loop manager
    LaunchedEffect(isBreathingActive, breathStage, countdown) {
        if (isBreathingActive) {
            delay(1000)
            if (countdown > 1) {
                countdown -= 1
            } else {
                when (breathStage) {
                    "Ready", "Hold Empty" -> {
                        breathStage = "Inhale"
                        countdown = 4
                    }
                    "Inhale" -> {
                        breathStage = "Hold Breath"
                        countdown = 4
                    }
                    "Hold Breath" -> {
                        breathStage = "Exhale"
                        countdown = 4
                    }
                    "Exhale" -> {
                        breathStage = "Hold Empty"
                        countdown = 4
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
        ) {
            // Emergency Disclaimer Banner (CRITICAL for play store compliance)
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
                    .testTag("emergency_disclaimer")
            ) {
                Column(modifier = Modifier.padding(24.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = "Urgent Warning Symbol",
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "CRISIS & EMERGENCY DISCLAIMER",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "CalmConnect is a support, discovery and self-care coaching network. It does NOT provide clinical diagnosis, hospital triage, or acute therapeutic interventions. If you are experiencing thoughts of self-harm or are in physical danger, please immediately contact local emergency responders (911 / 112) or dial the distress hotlines listed below.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.9f)
                    )
                }
            }

            // Interactive Grounding Breathing Loop Container (The Calm Engine)
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Distress Grounding Space",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Feeling panicked or racing? Slow down your heart rate with this regulated Box Breathing Loop.",
                        style = MaterialTheme.typography.bodySmall,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                    )

                    // Visual Breathing Ring
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(160.dp)
                            .background(
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.05f),
                                shape = CircleShape
                            )
                    ) {
                        // Changing size animation representing breathing lung volume
                        val currentScale = when (breathStage) {
                            "Inhale" -> 1.3f
                            "Hold Breath" -> 1.3f
                            "Exhale" -> 0.9f
                            else -> 0.9f
                        }

                        Box(
                            modifier = Modifier
                                .size((110 * currentScale).dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                    shape = CircleShape
                                )
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isBreathingActive) breathStage else "Paced loop",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (isBreathingActive) {
                                Text(
                                    text = "$countdown",
                                    style = MaterialTheme.typography.headlineLarge,
                                    fontWeight = FontWeight.Black,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            isBreathingActive = !isBreathingActive
                            if (isBreathingActive) {
                                breathStage = "Inhale"
                                countdown = 4
                            } else {
                                breathStage = "Ready"
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("panic_breathing_trigger")
                    ) {
                        Icon(
                            imageVector = if (isBreathingActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBreathingActive) "Pause Guided Cycle" else "Start Paced Cycle",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Global Distress Support Resources
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "24/7 Professional Crisis Hotlines",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    if (canManageHotlines) {
                        IconButton(
                            onClick = { viewModel?.setShowAddDialog(true) },
                            modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Hotline",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                    }
                }

                if (isLoadingHotlines) {
                    // Show loading spinner
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                    ) {
                        CircularProgressIndicator()
                    }
                } else if (hotlines.isEmpty()) {
                    // Fallback message
                    Text(
                        text = "No hotlines available right now. Please check back soon.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    // Display fetched hotlines
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        hotlines.forEach { hotline ->
                            HotlineCard(
                                hotline = hotline,
                                canDelete = canManageHotlines && (currentUser?.id == hotline.createdBy || currentUser?.role == "ADMIN"),
                                onDelete = { viewModel?.onDeleteHotline(hotline.id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog && viewModel != null) {
        AddHotlineDialog(
            onDismiss = { viewModel.setShowAddDialog(false) },
            onConfirm = { title, number, details, region, category ->
                viewModel.onAddHotline(title, number, details, region, category)
            },
            isLoading = uiState.isLoading,
            errorMessage = uiState.error,
            successMessage = uiState.successMessage
        )
    }
}

@Composable
fun AddHotlineDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String, String, String) -> Unit,
    isLoading: Boolean,
    errorMessage: String?,
    successMessage: String?
) {
    var title by remember { mutableStateOf("") }
    var number by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var region by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("CRISIS") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Support Hotline", style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (successMessage != null) {
                    Text(successMessage, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
                if (errorMessage != null) {
                    Text(errorMessage, color = MaterialTheme.colorScheme.error)
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Organization Title") })
                OutlinedTextField(value = number, onValueChange = { number = it }, label = { Text("Contact Number/Text") })
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Support Details") })
                OutlinedTextField(value = region, onValueChange = { region = it }, label = { Text("Region (e.g. US, UK, GLOBAL)") })

                Text("Category", style = MaterialTheme.typography.labelMedium)
                val categories = listOf("CRISIS", "LGBTQ", "WELLNESS", "DOMESTIC", "ADDICTION")
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    categories.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelMedium) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, number, details, region, category) },
                enabled = !isLoading && title.isNotBlank() && number.isNotBlank()
            ) {
                if (isLoading) CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                else Text("Add Resource")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun HotlineCard(
    hotline: HotlineEntity,
    canDelete: Boolean = false,
    onDelete: () -> Unit = {}
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = hotline.title,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hotline.region != "GLOBAL") {
                        Text(
                            text = "Region: ${hotline.region}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Badge for category
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = hotline.category,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(4.dp)
                        )
                    }

                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = hotline.number,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 4.dp)
            )

            Text(
                text = hotline.details,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            )

            // Show who added it (audit trail)
            if (hotline.createdByName.isNotBlank()) {
                Text(
                    text = "Added by ${hotline.createdByName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }
    }

}