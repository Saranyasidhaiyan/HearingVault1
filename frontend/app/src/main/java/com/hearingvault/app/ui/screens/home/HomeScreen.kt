package com.hearingvault.app.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hearingvault.app.ui.components.EmptyState
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.HealthcareHeroCard
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.LoadingState
import com.hearingvault.app.ui.components.PtaTrendChart
import com.hearingvault.app.ui.components.QuickActionTile
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.SectionHeader
import com.hearingvault.app.ui.components.SeverityBadge
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueAccent
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyMid
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.SeverityMild
import com.hearingvault.app.ui.theme.SeverityNormal
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.HomeViewModel
import com.hearingvault.app.util.AudiogramUtils
import java.time.LocalTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onOpenAudiogram: (Int) -> Unit,
    onNewAudiogram: () -> Unit,
    onOpenAudiogramsList: () -> Unit,
    onOpenCareDevices: () -> Unit,
    onOpenCareLogs: () -> Unit,
    onOpenCareDocs: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenHistory: () -> Unit,
) {
    val state by viewModel.uiState.collectAsState()

    val greeting = remember {
        val hour = LocalTime.now().hour
        when {
            hour < 12 -> "Good morning"
            hour < 17 -> "Good afternoon"
            else -> "Good evening"
        }
    }

    val initials = remember(state.userName) {
        state.userName
            .trim()
            .takeIf { it.isNotEmpty() }
            ?.first()
            ?.uppercaseChar()
            ?.toString()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(
                        text = if (state.userName.isNotBlank()) "$greeting, ${state.userName}" else "$greeting!",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Your personal eye & hearing health hub",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            actions = {
                IconButton(onClick = onOpenHistory) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = "Check-Ups History",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(onClick = onOpenCalendar) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "Health Calendar",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
                IconButton(onClick = { viewModel.refresh() }) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Refresh dashboard",
                        tint = MaterialTheme.colorScheme.secondary,
                    )
                }
                Box(
                    modifier = Modifier
                        .padding(end = 14.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(listOf(NavyPrimary, NavyMid)),
                        )
                        .border(2.dp, LightBlueSoft, CircleShape)
                        .clickable(onClick = onOpenProfile),
                    contentAlignment = Alignment.Center,
                ) {
                    if (initials != null) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Profile",
                            tint = PureWhite,
                            modifier = Modifier.size(22.dp),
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (state.error != null) {
                item {
                    ResponsiveContainer {
                        ErrorBanner(message = state.error!!, onRetry = { viewModel.refresh() })
                    }
                }
            }

            // Personalized Hero Health Banner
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
                                title = "Welcome to Hearing Vault",
                                subtitle = "Add your first audiogram test to unlock clinical graphs, trends, and personalized insights.",
                                actionLabel = "Add First Audiogram",
                                onAction = onNewAudiogram,
                            )
                        }
                    }
                }
            }

            // Eye Care & Hearing Care Featured Cards
            item {
                ResponsiveContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(title = "Sensory Care")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CareFeatureCard(
                                title = "Eye Care",
                                subtitle = "Exams & Rx notes",
                                metric = "${summary?.totalDocuments ?: 0} docs stored",
                                icon = Icons.Rounded.Visibility,
                                accentColor = SkyBlue,
                                containerTint = LightBlueSoft,
                                onClick = onOpenCareDocs,
                                modifier = Modifier.weight(1f),
                            )
                            CareFeatureCard(
                                title = "Hearing Care",
                                subtitle = "Audiograms & aids",
                                metric = "${summary?.totalAudiograms ?: 0} tests • ${summary?.activeDevices ?: 0} aids",
                                icon = Icons.Rounded.GraphicEq,
                                accentColor = NavyPrimary,
                                containerTint = Color(0xFFE3ECF6),
                                onClick = onOpenAudiogramsList,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            // Upcoming Appointments Section (real backend data)
            item {
                ResponsiveContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeader(
                            title = "Upcoming Check-Ups (${summary?.upcomingCheckupsCount ?: 0})",
                            actionLabel = "Care Hub",
                            onAction = onOpenCareDevices,
                        )
                        val checkups = summary?.upcomingCheckups.orEmpty()
                        VaultCard(onClick = onOpenCareDevices) {
                            if (checkups.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    checkups.forEachIndexed { idx, appt ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            IconBadge(
                                                icon = Icons.Rounded.EventAvailable,
                                                tint = SkyBlue,
                                                backgroundColor = LightBlueSoft,
                                                size = 42.dp,
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = appt.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                                Text(
                                                    text = listOf(appt.doctorName, appt.clinicName)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" • ")
                                                        .ifBlank { appt.category.replace("_", " ").replaceFirstChar { it.uppercase() } },
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Surface(
                                                color = LightBlueSoft,
                                                shape = RoundedCornerShape(999.dp),
                                            ) {
                                                Text(
                                                    text = appt.appointmentDate,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = NavyPrimary,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                        if (idx < checkups.lastIndex) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    IconBadge(
                                        icon = Icons.Rounded.EventAvailable,
                                        tint = NavyPrimary,
                                        backgroundColor = LightBlueSoft,
                                        size = 46.dp,
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "No upcoming check-ups",
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            text = "Schedule audiologist, ENT, or eye-care visits via the API.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Completed Appointments & Pending Reminders (real backend data)
            if (summary != null) {
                item {
                    ResponsiveContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = "Completed Appointments (${summary.completedAppointmentsCount})",
                            )
                            VaultCard {
                                if (summary.completedAppointments.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        summary.completedAppointments.forEachIndexed { idx, appt ->
                                            ReminderRow(
                                                icon = Icons.Rounded.VerifiedUser,
                                                tint = SeverityNormal,
                                                label = appt.title,
                                                value = appt.appointmentDate,
                                                onClick = onOpenCareDevices,
                                            )
                                            if (idx < summary.completedAppointments.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No completed appointments recorded yet.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    ResponsiveContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = "Pending Reminders (${summary.pendingRemindersCount})",
                                actionLabel = "Log Noise",
                                onAction = onOpenCareLogs,
                            )
                            VaultCard {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    if (summary.pendingReminders.isNotEmpty()) {
                                        summary.pendingReminders.forEachIndexed { idx, reminder ->
                                            ReminderRow(
                                                icon = Icons.Rounded.NotificationsActive,
                                                tint = SkyBlue,
                                                label = reminder.title,
                                                value = "Due ${reminder.dueDate}",
                                                onClick = onOpenCareDevices,
                                            )
                                            if (idx < summary.pendingReminders.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            }
                                        }
                                    } else {
                                        ReminderRow(
                                            icon = Icons.Rounded.NotificationsActive,
                                            tint = SeverityNormal,
                                            label = "All health reminders complete",
                                            value = "0 pending",
                                            onClick = onOpenCareDevices,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Recent Activities Feed (real backend data)
                item {
                    ResponsiveContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(title = "Recent Activities")
                            VaultCard {
                                if (summary.recentActivities.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        summary.recentActivities.forEachIndexed { idx, act ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                val (icon, tint) = when (act.activityType) {
                                                    "audiogram" -> Icons.Rounded.GraphicEq to NavyPrimary
                                                    "appointment" -> Icons.Rounded.EventAvailable to SeverityNormal
                                                    "log" -> Icons.Rounded.SurroundSound to SkyBlue
                                                    else -> Icons.Rounded.Description to SkyBlue
                                                }
                                                IconBadge(
                                                    icon = icon,
                                                    tint = tint,
                                                    backgroundColor = LightBlueSoft,
                                                    size = 38.dp,
                                                    iconSize = 18.dp,
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = act.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                    if (act.subtitle.isNotBlank()) {
                                                        Text(
                                                            text = act.subtitle,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = act.activityDate,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            if (idx < summary.recentActivities.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                            }
                                        }
                                    }
                                } else {
                                    Text(
                                        text = "No recent activity yet. Add a test, device, or listening log to get started.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reminder Summary Section
            if (summary != null) {
                item {
                    ResponsiveContainer {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeader(
                                title = "Reminder Summary",
                                actionLabel = "Log Noise",
                                onAction = onOpenCareLogs,
                            )
                            VaultCard {
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        IconBadge(
                                            icon = Icons.Rounded.NotificationsActive,
                                            tint = NavyPrimary,
                                            backgroundColor = LightBlueSoft,
                                            size = 38.dp,
                                            iconSize = 20.dp,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "30-Day Hearing Protection Goal",
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                text = "${summary.protectedPercent30Days}% of noisy sessions protected",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "${summary.protectedPercent30Days}%",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = SeverityNormal,
                                            fontWeight = FontWeight.Bold,
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { (summary.protectedPercent30Days / 100f).coerceIn(0f, 1f) },
                                        color = SkyBlue,
                                        trackColor = LightBlueSoft,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                    )

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    ReminderRow(
                                        icon = Icons.Rounded.WarningAmber,
                                        tint = if (summary.upcomingWarranties.isEmpty()) SeverityNormal else SeverityMild,
                                        label = "Device Warranties",
                                        value = if (summary.upcomingWarranties.isEmpty()) "All up to date" else "${summary.upcomingWarranties.size} expiring soon",
                                        onClick = onOpenCareDevices,
                                    )
                                    ReminderRow(
                                        icon = Icons.Rounded.Shield,
                                        tint = SkyBlue,
                                        label = "Listening Journal (30d)",
                                        value = "${summary.logsLast30Days} sessions • Tinnitus ${summary.avgTinnitus30Days}/10",
                                        onClick = onOpenCareLogs,
                                    )
                                    ReminderRow(
                                        icon = Icons.Rounded.Description,
                                        tint = NavyPrimary,
                                        label = "Clinical Reports",
                                        value = "${summary.totalDocuments} document(s) ready",
                                        onClick = onOpenCareDocs,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Quick Actions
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

            // PTA Trend Chart
            if (summary != null) {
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
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun CareFeatureCard(
    title: String,
    subtitle: String,
    metric: String,
    icon: ImageVector,
    accentColor: Color,
    containerTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    VaultCard(modifier = modifier, onClick = onClick) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconBadge(
                    icon = icon,
                    tint = accentColor,
                    backgroundColor = containerTint,
                    size = 42.dp,
                    iconSize = 22.dp,
                )
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Surface(
                color = containerTint,
                shape = RoundedCornerShape(999.dp),
            ) {
                Text(
                    text = metric,
                    style = MaterialTheme.typography.labelMedium,
                    color = accentColor,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun ReminderRow(
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold,
        )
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
