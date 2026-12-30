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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.hearingvault.app.ui.components.HealthcareHeroCard
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.KpiTile
import com.hearingvault.app.ui.components.LoadingState
import com.hearingvault.app.ui.components.PtaTrendChart
import com.hearingvault.app.ui.components.QuickActionTile
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.SectionHeader
import com.hearingvault.app.ui.components.SeverityBadge
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueAccent
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.SeverityMild
import com.hearingvault.app.ui.theme.SeverityNormal
import com.hearingvault.app.ui.theme.SkyBlue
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
    onOpenCareDocs: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .background(MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.GraphicEq,
                            contentDescription = null,
                            tint = PureWhite,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Column {
                        Text(
                            text = if (state.userName.isNotBlank()) "Hello, ${state.userName}" else "Hearing Vault",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Personal Hearing Health",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            },
            actions = {
                Surface(
                    onClick = { viewModel.refresh() },
                    color = MaterialTheme.colorScheme.surface,
                    shape = CircleShape,
                    shadowElevation = 1.dp,
                    modifier = Modifier.padding(end = 10.dp),
                ) {
                    IconButton(onClick = { viewModel.refresh() }) {
                        Icon(
                            Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (state.error != null) {
                item {
                    ResponsiveContainer {
                        ErrorBanner(message = state.error!!, onRetry = { viewModel.refresh() })
                    }
                }
            }

            // Signature Navy Healthcare Hero Card
            item {
                ResponsiveContainer {
                    val latest = summary?.latestAudiogram
                    if (latest != null) {
                        HealthcareHeroCard(onClick = { onOpenAudiogram(latest.id) }) {
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.VerifiedUser,
                                            contentDescription = null,
                                            tint = LightBlueAccent,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "LATEST AUDIOGRAM",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = LightBlueSoft,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    SeverityBadge(latest.overallSeverity)
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = latest.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = PureWhite,
                                )
                                Text(
                                    text = listOfNotNull(
                                        latest.testDate,
                                        latest.clinicName?.takeIf { it.isNotBlank() },
                                    ).joinToString(" • "),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = LightBlueSoft.copy(alpha = 0.85f),
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    HeroEarMetric(
                                        label = "Left Ear (X)",
                                        value = AudiogramUtils.formatDb(latest.leftPtaDb),
                                        dotColor = Color(0xFF7CC4FA),
                                        modifier = Modifier.weight(1f),
                                    )
                                    HeroEarMetric(
                                        label = "Right Ear (O)",
                                        value = AudiogramUtils.formatDb(latest.rightPtaDb),
                                        dotColor = Color(0xFFFCA5A5),
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    } else {
                        VaultCard {
                            EmptyState(
                                icon = Icons.Rounded.GraphicEq,
                                title = "No audiograms yet",
                                subtitle = "Record your first pure-tone test to unlock clinical graphs and hearing trends.",
                                actionLabel = "Add First Audiogram",
                                onAction = onNewAudiogram,
                            )
                        }
                    }
                }
            }

            // 4-Tile Responsive Quick Actions
            item {
                ResponsiveContainer {
                    Column {
                        SectionHeader(title = "Quick Actions")
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            QuickActionTile(
                                label = "New Test",
                                icon = Icons.Rounded.AddCircleOutline,
                                onClick = onNewAudiogram,
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionTile(
                                label = "Log Noise",
                                icon = Icons.Rounded.SurroundSound,
                                onClick = onOpenCareLogs,
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionTile(
                                label = "Devices",
                                icon = Icons.Rounded.Headphones,
                                onClick = onOpenCareDevices,
                                modifier = Modifier.weight(1f),
                            )
                            QuickActionTile(
                                label = "Reports",
                                icon = Icons.Rounded.Description,
                                onClick = onOpenCareDocs,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            if (summary != null) {
                // Health Metrics Grid
                item {
                    ResponsiveContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = "Vault Overview")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                KpiTile(
                                    label = "Audiograms",
                                    value = "${summary.totalAudiograms}",
                                    icon = Icons.Rounded.GraphicEq,
                                    tint = NavyPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                KpiTile(
                                    label = "Devices",
                                    value = "${summary.activeDevices}",
                                    icon = Icons.Rounded.MedicalServices,
                                    tint = SkyBlue,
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
                                    icon = Icons.Rounded.Shield,
                                    tint = SeverityNormal,
                                    modifier = Modifier.weight(1f),
                                )
                                KpiTile(
                                    label = "Documents",
                                    value = "${summary.totalDocuments}",
                                    icon = Icons.Rounded.Description,
                                    tint = SkyBlue,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }

                // PTA Trend Chart
                item {
                    ResponsiveContainer {
                        VaultCard {
                            Column {
                                Text(
                                    text = "Pure-Tone Average Trend",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold,
                                )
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
                }

                // 30-Day Listening Journal Card
                item {
                    ResponsiveContainer {
                        VaultCard(onClick = onOpenCareLogs) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    IconBadge(
                                        icon = Icons.Rounded.SurroundSound,
                                        tint = SkyBlue,
                                        backgroundColor = LightBlueSoft,
                                        size = 44.dp,
                                    )
                                    Column {
                                        Text(
                                            text = "30-Day Listening Journal",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${summary.logsLast30Days} sessions • Avg tinnitus ${summary.avgTinnitus30Days}/10",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                if (summary.avgEstimatedDb30Days != null) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(12.dp),
                                    ) {
                                        Text(
                                            text = "${summary.avgEstimatedDb30Days.toInt()} dB",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Upcoming Warranty Alerts
                if (summary.upcomingWarranties.isNotEmpty()) {
                    item {
                        ResponsiveContainer {
                            VaultCard(onClick = onOpenCareDevices) {
                                Column {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconBadge(
                                            icon = Icons.Rounded.WarningAmber,
                                            tint = SeverityMild,
                                            backgroundColor = Color(0xFFFEF3C7),
                                            size = 34.dp,
                                            iconSize = 18.dp,
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = "Upcoming Warranty Expirations",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(10.dp))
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
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun HeroEarMetric(
    label: String,
    value: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = PureWhite.copy(alpha = 0.13f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(dotColor, CircleShape),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = LightBlueSoft,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = PureWhite,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
