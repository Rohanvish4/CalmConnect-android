package com.calmconnect.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.calmconnect.ui.CalmConnectViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeAuthScreen(
    viewModel: CalmConnectViewModel,
    onAuthSuccess: () -> Unit
) {
    val authError by viewModel.authError.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    var isSignUpMode by remember { mutableStateOf(false) }

    // Form inputs state
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("PEER") }
    var specialization by remember { mutableStateOf("") }
    var qualifications by remember { mutableStateOf("") }
    var experience by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current

    BackHandler(enabled = isSignUpMode) {
        isSignUpMode = false
        viewModel.clearAuthError()
    }

    // Sleek color configuration mirroring modern surface styles
    val surfaceColor = Color(0xFFFFFFFF)
    val inputBgColor = Color(0xFFF0F4FA)
    val textPrimaryColor = Color(0xFF001E2F)
    val textSecondaryColor = Color(0xFF44474E)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFD1E4FF).copy(alpha = 0.6f),
                        Color(0xFFF7F9FF)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // App Branding Icon Section
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(88.dp)
                    .background(Color.White, RoundedCornerShape(26.dp))
                    .padding(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Spa,
                    contentDescription = "CalmConnect App Logo",
                    tint = Color(0xFF006495),
                    modifier = Modifier
                        .size(72.dp)
                        .background(Color(0xFFD1E4FF).copy(alpha = 0.4f), RoundedCornerShape(22.dp))
                        .padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = "CalmConnect",
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                color = textPrimaryColor,
                textAlign = TextAlign.Center,
                letterSpacing = (-0.5).sp
            )

            Text(
                text = "Peer Connection & Mental Health Discovery",
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = textSecondaryColor.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp, start = 16.dp, end = 16.dp)
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Unified Authentication Card container
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = surfaceColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = if (isSignUpMode) "Create an Account" else "Welcome Back",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = textPrimaryColor
                    )

                    // Error Message Display banner
                    AnimatedVisibility(
                        visible = authError != null,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFDAD6)),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ErrorOutline,
                                    contentDescription = "Error notification",
                                    tint = Color(0xFF410002)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = authError ?: "",
                                    color = Color(0xFF410002),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { viewModel.clearAuthError() },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Dismiss error",
                                        tint = Color(0xFF410002),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Conditional Field Additions for Sign-Up Flow
                    AnimatedVisibility(
                        visible = isSignUpMode,
                        enter = fadeIn(animationSpec = tween(200)) + expandVertically(),
                        exit = fadeOut(animationSpec = tween(200)) + shrinkVertically()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            OutlinedTextField(
                                value = displayName,
                                onValueChange = { displayName = it },
                                label = { Text("Display Name") },
                                leadingIcon = { Icon(Icons.Default.Person, null, tint = Color(0xFF006495)) },
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = inputBgColor,
                                    unfocusedContainerColor = inputBgColor,
                                    focusedBorderColor = Color(0xFF006495),
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("signup_display_name_input")
                            )

                            Column {
                                Text(
                                    text = "Account Type:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF006495),
                                    modifier = Modifier.padding(bottom = 6.dp, start = 4.dp)
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    FilterChip(
                                        selected = selectedRole == "PEER",
                                        onClick = { selectedRole = "PEER" },
                                        label = { Text("Peer User", fontWeight = FontWeight.SemiBold) },
                                        shape = RoundedCornerShape(12.dp),
                                        leadingIcon = if (selectedRole == "PEER") {
                                            { Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                    FilterChip(
                                        selected = selectedRole == "COUNSELLOR",
                                        onClick = { selectedRole = "COUNSELLOR" },
                                        label = { Text("Counsellor", fontWeight = FontWeight.SemiBold) },
                                        shape = RoundedCornerShape(12.dp),
                                        leadingIcon = if (selectedRole == "COUNSELLOR") {
                                            { Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp)) }
                                        } else null,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = bio,
                                onValueChange = { bio = it },
                                label = { Text("Short Bio / Wellness Motto") },
                                leadingIcon = { Icon(Icons.Default.Chat, null, tint = Color(0xFF006495)) },
                                shape = RoundedCornerShape(16.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = inputBgColor,
                                    unfocusedContainerColor = inputBgColor,
                                    focusedBorderColor = Color(0xFF006495),
                                    unfocusedBorderColor = Color.Transparent
                                ),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                modifier = Modifier.fillMaxWidth()
                            )

                            // Dynamic Secondary fields block specifically assigned to Counsellors
                            AnimatedVisibility(
                                visible = selectedRole == "COUNSELLOR",
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    OutlinedTextField(
                                        value = specialization, onValueChange = { specialization = it },
                                        label = { Text("Specialization (e.g., Burnout, CBT)") },
                                        leadingIcon = { Icon(Icons.Default.Star, null, tint = Color(0xFF006495)) },
                                        singleLine = true, shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = inputBgColor,
                                            unfocusedContainerColor = inputBgColor,
                                            focusedBorderColor = Color(0xFF006495),
                                            unfocusedBorderColor = Color.Transparent
                                        ),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = qualifications, onValueChange = { qualifications = it },
                                        label = { Text("Qualifications / Degree") },
                                        leadingIcon = { Icon(Icons.Default.School, null, tint = Color(0xFF006495)) },
                                        singleLine = true, shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = inputBgColor,
                                            unfocusedContainerColor = inputBgColor,
                                            focusedBorderColor = Color(0xFF006495),
                                            unfocusedBorderColor = Color.Transparent
                                        ),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    OutlinedTextField(
                                        value = experience, onValueChange = { experience = it },
                                        label = { Text("Years of Experience (e.g., 5 years)") },
                                        leadingIcon = { Icon(Icons.Default.WorkspacePremium, null, tint = Color(0xFF006495)) },
                                        singleLine = true, shape = RoundedCornerShape(16.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = inputBgColor,
                                            unfocusedContainerColor = inputBgColor,
                                            focusedBorderColor = Color(0xFF006495),
                                            unfocusedBorderColor = Color.Transparent
                                        ),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    Text(
                                        text = "Counsellor profiles are manually reviewed before appearing in directories.",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = textSecondaryColor.copy(alpha = 0.6f),
                                        modifier = Modifier.padding(start = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Primary Account Credentials Fields Setup
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email Address") },
                        leadingIcon = { Icon(Icons.Default.Email, null, tint = Color(0xFF006495)) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = inputBgColor,
                            unfocusedContainerColor = inputBgColor,
                            focusedBorderColor = Color(0xFF006495),
                            unfocusedBorderColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        ),
                        keyboardActions = KeyboardActions(onNext = { focusManager.moveFocus(FocusDirection.Down) }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_email_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        leadingIcon = { Icon(Icons.Default.Lock, null, tint = Color(0xFF006495)) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password",
                                    tint = textSecondaryColor
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = inputBgColor,
                            unfocusedContainerColor = inputBgColor,
                            focusedBorderColor = Color(0xFF006495),
                            unfocusedBorderColor = Color.Transparent
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("auth_password_input")
                    )

                    if (isSignUpMode) {
                        Text(
                            text = "Password must be at least 6 characters.",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = textSecondaryColor.copy(alpha = 0.6f),
                            modifier = Modifier.padding(start = 4.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Safe Execution Button Control Row
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.clearAuthError()
                            if (isSignUpMode) {
                                viewModel.handleSignUp(
                                    displayName = displayName, email = email, password = password,
                                    role = selectedRole, bio = bio, specialization = specialization,
                                    qualifications = qualifications,
                                    experience = experience.ifBlank { "0 years" },
                                    onSuccess = onAuthSuccess
                                )
                            } else {
                                viewModel.handleLogin(email = email, passwordSync = password, onSuccess = onAuthSuccess)
                            }
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF006495),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("auth_submit_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = Color.White
                            )
                        } else {
                            Text(
                                text = if (isSignUpMode) "Sign Up & Begin" else "Sign In Safely",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Sub-Card Navigation Button Toggler
            TextButton(
                onClick = {
                    isSignUpMode = !isSignUpMode
                    viewModel.clearAuthError()
                },
                modifier = Modifier.testTag("toggle_auth_mode")
            ) {
                Text(
                    text = if (isSignUpMode) "Already have an account? Sign In" else "Create a new CalmConnect account",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF006495)
                )
            }
        }
    }
}