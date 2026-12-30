package com.hearingvault.app.ui.screens.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hearingvault.app.ui.components.EmptyState
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.KpiTile
import com.hearingvault.app.ui.components.LoadingState
import com.hearingvault.app.ui.components.PtaTrendChart
import com.hearingvault.app.ui.components.SeverityBadge
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LeftEarBlue
import com.hearingvault.app.ui.theme.RightEarRed
import com.hearingvault.app.ui.theme.SeverityMild
import com.hearingvault.app.ui.viewmodel.HomeViewModel
import com.hearingvault.app.util.AudiogramUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenAudiogram: (Int) -> Unit,
    onNewAudiogram: () -> Unit,
    onOpenCareDevices: () -> Unit,
    onOpenCareLogs: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = if (state.userName.isNotBlank()) "Hello, ${state.userName}" else "Hearing Vault",
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = "Hearing health overview",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        if (state.isLoading && state.summary == null) {
            LoadingState("Loading your Hearing Vault...")
            return
        }

        val summary = state.summary
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.error != null) {
                item {
                    ErrorBanner(message = state.error!!, onRetry = { viewModel.refresh() })
                }
            }

            // Latest Audiogram Hero Card
            item {
                val latest = summary?.latestAudiogram
                if (latest != null) {
                    VaultCard(onClick = { onOpenAudiogram(latest.id) }) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "LATEST AUDIOGRAM",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold,
                                )
                                SeverityBadge(latest.overallSeverity)
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(latest.title, style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = listOfNotNull(
                                    latest.testDate,
                                    latest.clinicName?.takeIf { it.isNotBlank() },
                                ).joinToString(" • "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                EarPtaBox(
                                    earLabel = "Left Ear (X)",
                                    ptaDb = latest.leftPtaDb,
                                    accent = LeftEarBlue,
                                    modifier = Modifier.weight(1f),
                                )
                                EarPtaBox(
                                    earLabel = "Right Ear (O)",
                                    ptaDb = latest.rightPtaDb,
                                    accent = RightEarRed,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                } else {
                    VaultCard {
                        EmptyState(
                            icon = Icons.Default.GraphicEq,
                            title = "No audiograms yet",
                            subtitle = "Record your first pure-tone test to unlock trends and ear comparisons.",
                            actionLabel = "Add First Audiogram",
                            onAction = onNewAudiogram,
                        )
                    }
                }
            }

            // Quick Actions
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = onNewAudiogram,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Test")
                    }
                    OutlinedButton(
                        onClick = onOpenCareLogs,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Noise")
                    }
                }
            }

            // KPI Grid (2x2)
            if (summary != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KpiTile(
                                label = "Audiograms",
                                value = "${summary.totalAudiograms}",
                                icon = Icons.Default.GraphicEq,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            KpiTile(
                                label = "Active Devices",
                                value = "${summary.activeDevices}",
                                icon = Icons.Default.Headphones,
                                tint = LeftEarBlue,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            KpiTile(
                                label = "Protected (30d)",
                                value = "${summary.protectedPercent30Days}%",
                                icon = Icons.Default.Shield,
                                tint = Color(0xFF15803D),
                                modifier = Modifier.weight(1f),
                            )
                            KpiTile(
                                label = "Documents",
                                value = "${summary.totalDocuments}",
                                icon = Icons.Default.Description,
                                tint = SeverityMild,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // PTA Trend Chart
                item {
                    VaultCard {
                        Column {
                            Text("Pure-Tone Average Trend", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Lower dB HL indicates better sensitivity (500–4000 Hz average)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            PtaTrendChart(points = summary.ptaTrend)
                        }
                    }
                }

                // Noise & Tinnitus 30-day summary
                item {
                    VaultCard(onClick = onOpenCareLogs) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("30-Day Listening Journal", style = MaterialTheme.typography.titleMedium)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${summary.logsLast30Days} sessions logged • Avg tinnitus ${summary.avgTinnitus30Days}/10",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (summary.avgEstimatedDb30Days != null) {
                                Text(
                                    text = "${summary.avgEstimatedDb30Days.toInt()} dB",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Upcoming Warranty Alerts
                if (summary.upcomingWarranties.isNotEmpty()) {
                    item {
                        VaultCard(onClick = onOpenCareDevices) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = SeverityMild,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        "Upcoming Warranty Expirations",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                summary.upcomingWarranties.forEach { alert ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(alert.name, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            text = "Exp. ${alert.warrantyExpiry}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SeverityMild,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun EarPtaBox(
    earLabel: String,
    ptaDb: Double?,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(accent.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Column {
            Text(
                text = earLabel,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = AudiogramUtils.formatDb(ptaDb),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}
