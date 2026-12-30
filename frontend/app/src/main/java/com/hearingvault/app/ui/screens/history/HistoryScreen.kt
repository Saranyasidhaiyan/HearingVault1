package com.hearingvault.app.ui.screens.history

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hearingvault.app.ui.components.EmptyState
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.RightEarRed
import com.hearingvault.app.ui.theme.SeverityNormal
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.AppointmentViewModel
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.ui.viewmodel.EyeCareViewModel

private data class HistoryEntry(
    val id: String,
    val date: String,
    val title: String,
    val categoryKey: String,
    val categoryLabel: String,
    val statusLabel: String,
    val statusColor: Color,
    val icon: ImageVector,
    val tint: Color,
    val details: String,
    val notes: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    eyeCareViewModel: EyeCareViewModel,
    audiogramViewModel: AudiogramViewModel,
    appointmentViewModel: AppointmentViewModel,
    onBack: () -> Unit,
) {
    val eyeState by eyeCareViewModel.uiState.collectAsState()
    val hearingState by audiogramViewModel.uiState.collectAsState()
    val apptState by appointmentViewModel.uiState.collectAsState()

    var filter by remember { mutableStateOf("all") }

    LaunchedEffect(Unit) {
        eyeCareViewModel.loadRecords()
        audiogramViewModel.loadList()
        appointmentViewModel.loadAppointments()
    }

    val allEntries = remember(eyeState.records, hearingState.items, apptState.items) {
        val list = mutableListOf<HistoryEntry>()

        eyeState.records.forEach { rec ->
            list.add(
                HistoryEntry(
                    id = "eye-${rec.id}",
                    date = rec.lastCheckupDate,
                    title = rec.title,
                    categoryKey = "eye",
                    categoryLabel = "Eye Care",
                    statusLabel = "Completed",
                    statusColor = SeverityNormal,
                    icon = Icons.Rounded.Visibility,
                    tint = SkyBlue,
                    details = listOf(rec.doctorName, rec.clinicName, rec.appointmentDetails)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    notes = rec.notes,
                )
            )
        }

        hearingState.items.forEach { rec ->
            list.add(
                HistoryEntry(
                    id = "hearing-${rec.id}",
                    date = rec.testDate,
                    title = rec.title,
                    categoryKey = "hearing",
                    categoryLabel = "Hearing Care",
                    statusLabel = "Completed",
                    statusColor = SeverityNormal,
                    icon = Icons.Rounded.GraphicEq,
                    tint = NavyPrimary,
                    details = listOf(rec.audiologistName, rec.clinicName, rec.appointmentDetails)
                        .filter { it.isNotBlank() }
                        .joinToString(" • "),
                    notes = rec.notes,
                )
            )
        }

        apptState.items
            .filter { it.status == "completed" || it.status == "cancelled" }
            .forEach { appt ->
                val isCancelled = appt.status == "cancelled"
                list.add(
                    HistoryEntry(
                        id = "appt-${appt.id}",
                        date = appt.appointmentDate,
                        title = appt.title,
                        categoryKey = "appointment",
                        categoryLabel = if (appt.category == "eye") "Eye Visit" else "Hearing Visit",
                        statusLabel = if (isCancelled) "Cancelled" else "Completed",
                        statusColor = if (isCancelled) RightEarRed else SeverityNormal,
                        icon = Icons.Rounded.EventAvailable,
                        tint = if (appt.category == "eye") SkyBlue else NavyPrimary,
                        details = listOf(appt.doctorName, appt.clinicName, appt.appointmentTime.orEmpty())
                            .filter { it.isNotBlank() }
                            .joinToString(" • "),
                        notes = appt.notes,
                    )
                )
            }

        list.sortedByDescending { it.date }
    }

    val filtered = remember(allEntries, filter) {
        if (filter == "all") allEntries else allEntries.filter { it.categoryKey == filter }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Check-Ups History",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${filtered.size} previous record(s)",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            eyeCareViewModel.loadRecords()
                            audiogramViewModel.loadList()
                            appointmentViewModel.loadAppointments()
                        },
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = MaterialTheme.colorScheme.secondary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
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
                    listOf(
                        "all" to "All",
                        "eye" to "Eye Care",
                        "hearing" to "Hearing Care",
                        "appointment" to "Appointments",
                    ).forEach { (code, label) ->
                        FilterChip(
                            selected = filter == code,
                            onClick = { filter = code },
                            label = { Text(label) },
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = "No history records yet",
                    subtitle = "Completed eye check-ups, hearing tests, and previous appointments will appear here.",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(filtered, key = { it.id }) { entry ->
                        ResponsiveContainer {
                            VaultCard {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        IconBadge(
                                            icon = entry.icon,
                                            tint = entry.tint,
                                            backgroundColor = LightBlueSoft,
                                            size = 42.dp,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entry.title,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                            )
                                            Text(
                                                text = "${entry.date} • ${entry.categoryLabel}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Surface(
                                            color = entry.statusColor.copy(alpha = 0.12f),
                                            shape = RoundedCornerShape(999.dp),
                                        ) {
                                            Text(
                                                text = entry.statusLabel,
                                                color = entry.statusColor,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            )
                                        }
                                    }

                                    if (entry.details.isNotBlank() || entry.notes.isNotBlank()) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                    if (entry.details.isNotBlank()) {
                                        Text(
                                            text = entry.details,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    if (entry.notes.isNotBlank()) {
                                        Text(
                                            text = entry.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(16.dp)) }
                }
            }
        }
    }
}
