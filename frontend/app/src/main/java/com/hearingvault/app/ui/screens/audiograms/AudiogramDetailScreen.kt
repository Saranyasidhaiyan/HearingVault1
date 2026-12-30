package com.hearingvault.app.ui.screens.audiograms

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.hearingvault.app.ui.components.AudiogramChart
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.LoadingState
import com.hearingvault.app.ui.components.SeverityBadge
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LeftEarBlue
import com.hearingvault.app.ui.theme.RightEarRed
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.util.AudiogramUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiogramDetailScreen(
    audiogramId: Int,
    viewModel: AudiogramViewModel,
    onBack: () -> Unit,
    onEdit: (Int) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var showLeft by remember { mutableStateOf(true) }
    var showRight by remember { mutableStateOf(true) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showComparePicker by remember { mutableStateOf(false) }

    LaunchedEffect(audiogramId) {
        viewModel.loadDetail(audiogramId)
    }

    val record = state.selected?.takeIf { it.id == audiogramId }
    val otherRecords = remember(state.items, record?.id) {
        if (record == null) emptyList() else state.items.filter { it.id != record.id }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Audiogram Details") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (record != null) {
                        IconButton(onClick = { onEdit(record.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { showDeleteConfirm = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                },
            )
        }
    ) { innerPadding ->
        if (state.isLoading && record == null) {
            Column(modifier = Modifier.padding(innerPadding)) {
                LoadingState("Loading audiogram...")
            }
            return@Scaffold
        }

        if (record == null) {
            Column(modifier = Modifier.padding(innerPadding).padding(16.dp)) {
                ErrorBanner(
                    message = state.error ?: "Audiogram not found.",
                    onRetry = { viewModel.loadDetail(audiogramId) },
                )
            }
            return@Scaffold
        }

        val leftAir = record.thresholds
            .filter { it.ear == "left" && it.conduction == "air" }
            .associate { it.frequencyHz to it.thresholdDb }
        val rightAir = record.thresholds
            .filter { it.ear == "right" && it.conduction == "air" }
            .associate { it.frequencyHz to it.thresholdDb }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.error != null) {
                item { ErrorBanner(state.error!!) }
            }

            // Header summary
            item {
                VaultCard {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = record.title,
                                style = MaterialTheme.typography.headlineSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            SeverityBadge(record.overallSeverity)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${record.testDate} • ${AudiogramUtils.testTypeLabel(record.testType)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (record.clinicName.isNotBlank() || record.audiologistName.isNotBlank()) {
                            Text(
                                text = listOf(record.clinicName, record.audiologistName)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                            Column {
                                Text("Left PTA", style = MaterialTheme.typography.labelMedium, color = LeftEarBlue)
                                Text(AudiogramUtils.formatDb(record.leftPtaDb), style = MaterialTheme.typography.titleLarge)
                            }
                            Column {
                                Text("Right PTA", style = MaterialTheme.typography.labelMedium, color = RightEarRed)
                                Text(AudiogramUtils.formatDb(record.rightPtaDb), style = MaterialTheme.typography.titleLarge)
                            }
                        }
                    }
                }
            }

            // Clinical Audiogram Chart
            item {
                VaultCard {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Clinical Audiogram", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(
                                    selected = showLeft,
                                    onClick = { showLeft = !showLeft },
                                    label = { Text("L (X)") },
                                )
                                FilterChip(
                                    selected = showRight,
                                    onClick = { showRight = !showRight },
                                    label = { Text("R (O)") },
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AudiogramChart(
                            thresholds = record.thresholds,
                            showLeft = showLeft,
                            showRight = showRight,
                            height = 290.dp,
                        )
                    }
                }
            }

            // Threshold table
            item {
                VaultCard {
                    Column {
                        Text("Air Conduction Thresholds (dB HL)", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("Freq", modifier = Modifier.weight(1f), fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                            Text("Left (X)", modifier = Modifier.weight(1f), color = LeftEarBlue, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                            Text("Right (O)", modifier = Modifier.weight(1f), color = RightEarRed, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        HorizontalDivider()
                        AudiogramUtils.standardFrequencies.forEach { freq ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                            ) {
                                Text("$freq Hz", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(leftAir[freq]?.let { "$it dB" } ?: "--", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                Text(rightAir[freq]?.let { "$it dB" } ?: "--", modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    }
                }
            }

            // Compare button & result
            if (otherRecords.isNotEmpty()) {
                item {
                    OutlinedButton(
                        onClick = { showComparePicker = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.CompareArrows, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Compare with Another Audiogram")
                    }
                }
            }

            state.comparison?.let { cmp ->
                item {
                    VaultCard {
                        Column {
                            Text(
                                text = "Comparison vs ${cmp.other.title}",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Positive Δ means higher threshold (worse sensitivity) in ${cmp.other.testDate}.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                                Text(
                                    text = "Left Δ PTA: ${formatDelta(cmp.leftPtaDeltaDb)}",
                                    color = LeftEarBlue,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = "Right Δ PTA: ${formatDelta(cmp.rightPtaDeltaDb)}",
                                    color = RightEarRed,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }

            if (record.notes.isNotBlank()) {
                item {
                    VaultCard {
                        Column {
                            Text("Clinical Notes", style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(record.notes, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }

    if (showDeleteConfirm && record != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Audiogram?") },
            text = { Text("Remove \"${record.title}\" permanently from your Hearing Vault?") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteAudiogram(record.id, onBack)
                    },
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            },
        )
    }

    if (showComparePicker && record != null) {
        AlertDialog(
            onDismissRequest = { showComparePicker = false },
            title = { Text("Select Audiogram to Compare") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    otherRecords.forEach { other ->
                        OutlinedButton(
                            onClick = {
                                showComparePicker = false
                                viewModel.compareWith(record.id, other.id)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("${other.title} (${other.testDate})")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showComparePicker = false }) { Text("Close") }
            },
        )
    }
}

private fun formatDelta(delta: Double?): String = when {
    delta == null -> "--"
    delta > 0 -> String.format("+%.1f dB", delta)
    else -> String.format("%.1f dB", delta)
}
