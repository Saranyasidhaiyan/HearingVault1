package com.hearingvault.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MedicalInformation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.HealthcareHeroCard
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.SeverityBadge
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.screens.auth.ServerUrlDialog
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: ProfileViewModel,
    onLoggedOut: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var showServerDialog by remember { mutableStateOf(false) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showPasswordDialog by remember { mutableStateOf(false) }

    val initials = remember(state.user?.fullName) {
        state.user?.fullName
            ?.trim()
            ?.split(Regex("\\s+"))
            ?.filter { it.isNotEmpty() }
            ?.take(2)
            ?.joinToString("") { it.first().uppercaseChar().toString() }
            ?.ifBlank { "HV" } ?: "HV"
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Profile & Settings") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.error != null) {
                item {
                    ResponsiveContainer {
                        ErrorBanner(state.error!!, onRetry = { viewModel.loadProfile() })
                    }
                }
            }
            if (state.statusMessage != null) {
                item {
                    ResponsiveContainer {
                        Text(
                            text = state.statusMessage!!,
                            color = MaterialTheme.colorScheme.secondary,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Navy gradient profile header card
            item {
                ResponsiveContainer {
                    HealthcareHeroCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .background(PureWhite, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initials,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = state.user?.fullName ?: "Hearing Vault Member",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = PureWhite,
                                )
                                Text(
                                    text = state.user?.email ?: "",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LightBlueSoft.copy(alpha = 0.88f),
                                )
                                if (!state.user?.phoneNumber.isNullOrBlank()) {
                                    Text(
                                        text = state.user?.phoneNumber ?: "",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LightBlueSoft.copy(alpha = 0.82f),
                                    )
                                }
                                if (!state.user?.dateOfBirth.isNullOrBlank()) {
                                    Text(
                                        text = "DOB: ${state.user?.dateOfBirth}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LightBlueSoft.copy(alpha = 0.78f),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Account actions
            item {
                ResponsiveContainer {
                    VaultCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedButton(
                                onClick = { showEditProfile = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Edit Profile")
                            }
                            OutlinedButton(
                                onClick = { showPasswordDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Password")
                            }
                        }
                    }
                }
            }

            // Backend connection card
            item {
                ResponsiveContainer {
                    VaultCard {
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconBadge(
                                    icon = Icons.Rounded.Dns,
                                    tint = SkyBlue,
                                    backgroundColor = LightBlueSoft,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Backend API Server", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = state.serverUrl,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = { showServerDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Configure & Test API URL")
                            }
                        }
                    }
                }
            }

            // WHO hearing grade reference card
            item {
                ResponsiveContainer {
                    VaultCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                IconBadge(
                                    icon = Icons.Rounded.MedicalInformation,
                                    tint = NavyPrimary,
                                    backgroundColor = LightBlueSoft,
                                    size = 36.dp,
                                    iconSize = 18.dp,
                                )
                                Text("WHO Hearing Grade Reference", style = MaterialTheme.typography.titleMedium)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            listOf(
                                "normal" to "≤ 25 dB HL",
                                "mild" to "26 – 40 dB HL",
                                "moderate" to "41 – 55 dB HL",
                                "moderately_severe" to "56 – 70 dB HL",
                                "severe" to "71 – 90 dB HL",
                                "profound" to "> 90 dB HL",
                            ).forEach { (code, range) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SeverityBadge(code)
                                    Text(
                                        text = range,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Sign Out
            item {
                ResponsiveContainer {
                    Button(
                        onClick = { viewModel.logout(onLoggedOut) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Sign Out", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }

    if (showServerDialog) {
        ServerUrlDialog(
            currentUrl = state.serverUrl,
            statusMessage = state.connectionMessage,
            onDismiss = { showServerDialog = false },
            onSaveAndTest = { viewModel.saveAndTestServerUrl(it) },
        )
    }

    if (showEditProfile) {
        var name by remember { mutableStateOf(state.user?.fullName ?: "") }
        var phone by remember { mutableStateOf(state.user?.phoneNumber ?: "") }
        var dob by remember { mutableStateOf(state.user?.dateOfBirth ?: "") }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    onClick = {
                        viewModel.updateProfile(name, phone, dob.ifBlank { null }, state.user?.preferredUnit ?: "db_hl")
                        showEditProfile = false
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditProfile = false }) { Text("Cancel") } },
        )
    }

    if (showPasswordDialog) {
        var current by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = { Text("Change Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = current, onValueChange = { current = it }, label = { Text("Current Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = newPw, onValueChange = { newPw = it }, label = { Text("New Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(14.dp))
                    OutlinedTextField(value = confirm, onValueChange = { confirm = it }, label = { Text("Confirm New Password") }, visualTransformation = PasswordVisualTransformation(), singleLine = true, shape = RoundedCornerShape(14.dp))
                }
            },
            confirmButton = {
                Button(
                    shape = RoundedCornerShape(12.dp),
                    enabled = current.isNotBlank() && newPw.length >= 8 && newPw == confirm,
                    onClick = {
                        viewModel.changePassword(current, newPw, confirm) { showPasswordDialog = false }
                    },
                ) { Text("Update") }
            },
            dismissButton = { TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") } },
        )
    }
}
