package com.hearingvault.app.ui.screens.eyecare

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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hearingvault.app.data.model.EyeCareRecordDto
import com.hearingvault.app.data.model.EyeCareRecordRequest
import com.hearingvault.app.ui.components.EmptyState
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.HealthcareHeroCard
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.LoadingState
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.SectionHeader
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.EyeCareViewModel
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EyeCareScreen(
    viewModel: EyeCareViewModel,
    onOpenReports: () -> Unit,
    onOpenAppointments: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var showForm by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<EyeCareRecordDto?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadRecords()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Eye Care", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Check-up dates, notes & appointment details",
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
                Icon(Icons.Rounded.Add, contentDescription = "Add eye check-up")
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.error != null) {
                item {
                    ResponsiveContainer {
                        ErrorBanner(state.error!!, onRetry = { viewModel.loadRecords() })
                    }
                }
            }

            item {
                ResponsiveContainer {
                    HealthcareHeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(Icons.Rounded.Visibility, contentDescription = null, tint = PureWhite)
                                Text(
                                    text = "EYE CARE MODULE",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LightBlueSoft,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "${state.records.size} Check-Up Record(s)",
                                style = MaterialTheme.typography.headlineSmall,
                                color = PureWhite,
                            )
                            val nextDate = state.records
                                .mapNotNull { it.nextCheckupDate }
                                .minOrNull()
                            Text(
                                text = if (nextDate != null) "Next recommended check-up: $nextDate" else "Tap + to add your last and next eye exam.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = LightBlueSoft.copy(alpha = 0.88f),
                            )
                        }
                    }
                }
            }

            item {
                ResponsiveContainer {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(onClick = { editing = null; showForm = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text("Add Check-Up")
                        }
                        Button(onClick = onOpenReports, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.EventAvailable, contentDescription = null)
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text("Reports")
                        }
                    }
                }
            }

            item {
                ResponsiveContainer {
                    SectionHeader(title = "Check-Up History")
                }
            }

            if (state.isLoading && state.records.isEmpty()) {
                item { LoadingState("Loading eye care records...") }
            } else if (state.records.isEmpty()) {
                item {
                    ResponsiveContainer {
                        VaultCard {
                            EmptyState(
                                icon = Icons.Rounded.RemoveRedEye,
                                title = "No eye check-ups yet",
                                subtitle = "Record previous check-up dates, recommended next dates, doctor details, and notes.",
                                actionLabel = "Add First Check-Up",
                                onAction = { editing = null; showForm = true },
                            )
                        }
                    }
                }
            } else {
                items(state.records, key = { it.id }) { rec ->
                    ResponsiveContainer {
                        VaultCard(onClick = { editing = rec; showForm = true }) {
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
                                            icon = Icons.Rounded.Visibility,
                                            tint = SkyBlue,
                                            backgroundColor = LightBlueSoft,
                                            size = 40.dp,
                                        )
                                        Column {
                                            Text(rec.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "Last: ${rec.lastCheckupDate}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteRecord(rec.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete record")
                                    }
                                }

                                if (!rec.nextCheckupDate.isNullOrBlank()) {
                                    Surface(
                                        color = LightBlueSoft,
                                        shape = RoundedCornerShape(999.dp),
                                    ) {
                                        Text(
                                            text = "Recommended next check-up: ${rec.nextCheckupDate}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NavyPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        )
                                    }
                                }

                                val details = listOf(rec.doctorName, rec.clinicName, rec.appointmentDetails)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • ")
                                if (details.isNotBlank()) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    Text(
                                        text = details,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                if (rec.notes.isNotBlank()) {
                                    Text(rec.notes, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showForm) {
        EyeCareFormDialog(
            initial = editing,
            isSaving = state.isSaving,
            onDismiss = { showForm = false },
            onSave = { req ->
                viewModel.saveRecord(editing?.id, req) { showForm = false }
            },
        )
    }
}

@Composable
private fun EyeCareFormDialog(
    initial: EyeCareRecordDto?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (EyeCareRecordRequest) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var lastDate by remember { mutableStateOf(initial?.lastCheckupDate ?: LocalDate.now().toString()) }
    var nextDate by remember { mutableStateOf(initial?.nextCheckupDate ?: "") }
    var doctor by remember { mutableStateOf(initial?.doctorName ?: "") }
    var clinic by remember { mutableStateOf(initial?.clinicName ?: "") }
    var apptDetails by remember { mutableStateOf(initial?.appointmentDetails ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(if (initial == null) "Add Eye Check-Up" else "Edit Eye Check-Up") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Check-Up Title *") }, placeholder = { Text("Annual Eye Exam") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = lastDate, onValueChange = { lastDate = it }, label = { Text("Previous Check-Up Date (YYYY-MM-DD) *") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = nextDate, onValueChange = { nextDate = it }, label = { Text("Recommended Next Date (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = doctor, onValueChange = { doctor = it }, label = { Text("Doctor / Optometrist Name") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = clinic, onValueChange = { clinic = it }, label = { Text("Clinic / Hospital") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = apptDetails, onValueChange = { apptDetails = it }, label = { Text("Appointment Details / Slot") }, placeholder = { Text("10:30 AM, Room 204") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Prescription Changes") }, minLines = 3, shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving && title.isNotBlank() && lastDate.isNotBlank(),
                onClick = {
                    onSave(
                        EyeCareRecordRequest(
                            title = title.trim(),
                            lastCheckupDate = lastDate.trim(),
                            nextCheckupDate = nextDate.trim().ifBlank { null },
                            doctorName = doctor.trim(),
                            clinicName = clinic.trim(),
                            appointmentDetails = apptDetails.trim(),
                            notes = notes.trim(),
                        )
                    )
                },
            ) { Text(if (isSaving) "Saving..." else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
