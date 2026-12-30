package com.hearingvault.app.ui.screens.appointments

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hearingvault.app.data.model.AppointmentBriefDto
import com.hearingvault.app.data.model.AppointmentRequest
import com.hearingvault.app.ui.components.EmptyState
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.LoadingState
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.RightEarRed
import com.hearingvault.app.ui.theme.SeverityNormal
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.AppointmentViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsScreen(
    viewModel: AppointmentViewModel,
    onBackToCare: (() -> Unit)? = null,
) {
    val state by viewModel.uiState.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AppointmentBriefDto?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadAppointments()
    }

    val filters = listOf(
        "all" to "All",
        "upcoming" to "Upcoming",
        "completed" to "Completed",
        "cancelled" to "Cancelled",
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Appointments", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Eye & Hearing check-up scheduling",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editing = null; showForm = true },
                shape = RoundedCornerShape(18.dp),
                containerColor = NavyPrimary,
                contentColor = PureWhite,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Book appointment")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ResponsiveContainer {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    filters.forEach { (code, label) ->
                        FilterChip(
                            selected = state.statusFilter == code,
                            onClick = { viewModel.setStatusFilter(code) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (state.error != null) {
                ResponsiveContainer {
                    ErrorBanner(
                        message = state.error!!,
                        onRetry = { viewModel.loadAppointments() },
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            if (state.isLoading && state.items.isEmpty()) {
                LoadingState("Loading appointments...")
            } else if (state.items.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.EventAvailable,
                    title = "No appointments yet",
                    subtitle = "Book eye or hearing check-ups and track upcoming, completed, or cancelled visits.",
                    actionLabel = "Book Appointment",
                    onAction = { editing = null; showForm = true },
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.items, key = { it.id }) { appt ->
                        ResponsiveContainer {
                            VaultCard(onClick = { editing = appt; showForm = true }) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            IconBadge(
                                                icon = if (appt.category == "eye") Icons.Rounded.Visibility else Icons.Rounded.GraphicEq,
                                                tint = if (appt.category == "eye") SkyBlue else NavyPrimary,
                                                backgroundColor = LightBlueSoft,
                                                size = 42.dp,
                                            )
                                            Column {
                                                Text(appt.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = buildString {
                                                        append(appt.appointmentDate)
                                                        if (!appt.appointmentTime.isNullOrBlank()) append(" • ${appt.appointmentTime}")
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                        StatusBadge(status = appt.status)
                                    }

                                    val meta = listOf(appt.doctorName, appt.clinicName)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" • ")
                                    if (meta.isNotBlank()) {
                                        Text(meta, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    if (appt.notes.isNotBlank()) {
                                        Text(appt.notes, style = MaterialTheme.typography.bodyMedium)
                                    }

                                    if (appt.status == "upcoming") {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { viewModel.markCompleted(appt) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SeverityNormal)
                                                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                                Text("Complete")
                                            }
                                            OutlinedButton(
                                                onClick = { viewModel.cancelAppointment(appt) },
                                                modifier = Modifier.weight(1f),
                                            ) {
                                                Icon(Icons.Rounded.Cancel, contentDescription = null, tint = RightEarRed)
                                                Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                                                Text("Cancel", color = RightEarRed)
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

    if (showForm) {
        AppointmentFormDialog(
            initial = editing,
            isSaving = state.isSaving,
            onDismiss = { showForm = false },
            onSave = { req ->
                viewModel.saveAppointment(editing?.id, req) { showForm = false }
            },
        )
    }
}

@Composable
private fun StatusBadge(status: String) {
    val (fg, bg, label) = when (status) {
        "completed" -> Triple(SeverityNormal, Color(0xFFCCFBF1), "Completed")
        "cancelled" -> Triple(RightEarRed, Color(0xFFFEE2E2), "Cancelled")
        else -> Triple(NavyPrimary, LightBlueSoft, "Upcoming")
    }
    Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
        Text(
            text = label,
            color = fg,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun AppointmentFormDialog(
    initial: AppointmentBriefDto?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (AppointmentRequest) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var category by remember { mutableStateOf(initial?.category ?: "hearing") }
    var doctor by remember { mutableStateOf(initial?.doctorName ?: "") }
    var clinic by remember { mutableStateOf(initial?.clinicName ?: "") }
    var date by remember { mutableStateOf(initial?.appointmentDate ?: LocalDate.now().plusDays(7).toString()) }
    var time by remember { mutableStateOf(initial?.appointmentTime ?: "10:30") }
    var status by remember { mutableStateOf(initial?.status ?: "upcoming") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(if (initial == null) "Book Appointment" else "Edit Appointment") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, placeholder = { Text("Annual Hearing Check-Up") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("hearing" to "Hearing", "eye" to "Eye", "ent" to "ENT").forEach { (c, l) ->
                        FilterChip(selected = category == c, onClick = { category = c }, label = { Text(l) })
                    }
                }
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Date (YYYY-MM-DD) *") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (HH:MM)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = doctor, onValueChange = { doctor = it }, label = { Text("Doctor / Specialist") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = clinic, onValueChange = { clinic = it }, label = { Text("Clinic / Hospital") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                if (initial != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("upcoming" to "Upcoming", "completed" to "Done", "cancelled" to "Cancel").forEach { (c, l) ->
                            FilterChip(selected = status == c, onClick = { status = c }, label = { Text(l) })
                        }
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, minLines = 2, shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving && title.isNotBlank() && date.isNotBlank(),
                onClick = {
                    onSave(
                        AppointmentRequest(
                            title = title.trim(),
                            category = category,
                            doctorName = doctor.trim(),
                            clinicName = clinic.trim(),
                            appointmentDate = date.trim(),
                            appointmentTime = time.trim().ifBlank { null },
                            status = status,
                            notes = notes.trim(),
                        )
                    )
                },
            ) { Text(if (isSaving) "Saving..." else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
