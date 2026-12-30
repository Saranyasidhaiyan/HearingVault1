package com.hearingvault.app.ui.screens.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.SectionHeader
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.SeverityMild
import com.hearingvault.app.ui.theme.SeverityNormal
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.AppointmentViewModel
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.ui.viewmodel.EyeCareViewModel
import com.hearingvault.app.ui.viewmodel.HomeViewModel
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private enum class CalendarEventType(val label: String, val color: Color, val icon: ImageVector) {
    EYE("Eye", SkyBlue, Icons.Rounded.Visibility),
    HEARING("Hearing", NavyPrimary, Icons.Rounded.GraphicEq),
    APPOINTMENT("Visit", SeverityNormal, Icons.Rounded.EventAvailable),
    REMINDER("Reminder", SeverityMild, Icons.Rounded.NotificationsActive),
}

private data class CalendarEventItem(
    val id: String,
    val date: LocalDate,
    val title: String,
    val subtitle: String,
    val type: CalendarEventType,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    homeViewModel: HomeViewModel,
    eyeCareViewModel: EyeCareViewModel,
    audiogramViewModel: AudiogramViewModel,
    appointmentViewModel: AppointmentViewModel,
    onBack: () -> Unit,
) {
    val homeState by homeViewModel.uiState.collectAsState()
    val eyeState by eyeCareViewModel.uiState.collectAsState()
    val hearingState by audiogramViewModel.uiState.collectAsState()
    val apptState by appointmentViewModel.uiState.collectAsState()

    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }

    LaunchedEffect(Unit) {
        homeViewModel.refresh()
        eyeCareViewModel.loadRecords()
        audiogramViewModel.loadList()
        appointmentViewModel.loadAppointments()
    }

    val eventsByDate = remember(eyeState.records, hearingState.items, apptState.items, homeState.summary) {
        val list = mutableListOf<CalendarEventItem>()

        eyeState.records.forEach { rec ->
            parseDate(rec.lastCheckupDate)?.let { d ->
                list.add(CalendarEventItem("eye-last-${rec.id}", d, rec.title, "Eye check-up", CalendarEventType.EYE))
            }
            parseDate(rec.nextCheckupDate)?.let { d ->
                list.add(CalendarEventItem("eye-next-${rec.id}", d, "${rec.title} (Next)", "Recommended eye check-up", CalendarEventType.EYE))
            }
        }

        hearingState.items.forEach { rec ->
            parseDate(rec.testDate)?.let { d ->
                list.add(CalendarEventItem("hear-last-${rec.id}", d, rec.title, "Hearing check-up", CalendarEventType.HEARING))
            }
            parseDate(rec.nextCheckupDate)?.let { d ->
                list.add(CalendarEventItem("hear-next-${rec.id}", d, "${rec.title} (Next)", "Recommended hearing check-up", CalendarEventType.HEARING))
            }
        }

        apptState.items.forEach { appt ->
            parseDate(appt.appointmentDate)?.let { d ->
                list.add(
                    CalendarEventItem(
                        id = "appt-${appt.id}",
                        date = d,
                        title = appt.title,
                        subtitle = "${appt.status.replaceFirstChar { it.uppercase() }}${if (appt.appointmentTime != null) " • ${appt.appointmentTime}" else ""}",
                        type = CalendarEventType.APPOINTMENT,
                    )
                )
            }
        }

        homeState.summary?.pendingReminders?.forEach { rem ->
            parseDate(rem.dueDate)?.let { d ->
                list.add(
                    CalendarEventItem(
                        id = "rem-${rem.id}",
                        date = d,
                        title = rem.title,
                        subtitle = "Pending reminder",
                        type = CalendarEventType.REMINDER,
                    )
                )
            }
        }

        list.groupBy { it.date }
    }

    val selectedEvents = eventsByDate[selectedDate].orEmpty()
    val firstDayOfMonth = currentMonth.atDay(1)
    val startOffset = firstDayOfMonth.dayOfWeek.value - 1 // Mon = 0 .. Sun = 6
    val totalDays = currentMonth.lengthOfMonth()
    val monthTitle = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentMonth.year}"

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Health Calendar",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ResponsiveContainer {
                    VaultCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                                    Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = NavyPrimary)
                                }
                                Text(
                                    text = monthTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.Bold,
                                )
                                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = NavyPrimary)
                                }
                            }

                            Row(modifier = Modifier.fillMaxWidth()) {
                                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dayName ->
                                    Text(
                                        text = dayName,
                                        modifier = Modifier.weight(1f),
                                        textAlign = TextAlign.Center,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }

                            val cells = startOffset + totalDays
                            val rows = (cells + 6) / 7
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (r in 0 until rows) {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        for (c in 0 until 7) {
                                            val index = r * 7 + c
                                            val dayNum = index - startOffset + 1
                                            if (dayNum < 1 || dayNum > totalDays) {
                                                Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                            } else {
                                                val date = currentMonth.atDay(dayNum)
                                                val isSelected = date == selectedDate
                                                val isToday = date == LocalDate.now()
                                                val dayEvents = eventsByDate[date].orEmpty()
                                                val dotColors = dayEvents.map { it.type.color }.distinct().take(3)

                                                Box(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .aspectRatio(1f)
                                                        .padding(2.dp)
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .background(
                                                            when {
                                                                isSelected -> NavyPrimary
                                                                isToday -> LightBlueSoft
                                                                else -> Color.Transparent
                                                            }
                                                        )
                                                        .then(
                                                            if (isToday && !isSelected) {
                                                                Modifier.border(1.dp, SkyBlue, RoundedCornerShape(12.dp))
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .clickable { selectedDate = date },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                        Text(
                                                            text = dayNum.toString(),
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) PureWhite else MaterialTheme.colorScheme.onSurface,
                                                        )
                                                        if (dotColors.isNotEmpty()) {
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                                dotColors.forEach { dot ->
                                                                    Box(
                                                                        modifier = Modifier
                                                                            .size(5.dp)
                                                                            .background(
                                                                                if (isSelected) PureWhite else dot,
                                                                                CircleShape,
                                                                            ),
                                                                    )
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

                            // Legend
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                            ) {
                                CalendarEventType.entries.forEach { type ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(type.color, CircleShape),
                                        )
                                        Text(
                                            text = type.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                ResponsiveContainer {
                    SectionHeader(title = "Events on $selectedDate (${selectedEvents.size})")
                }
            }

            if (selectedEvents.isEmpty()) {
                item {
                    ResponsiveContainer {
                        VaultCard {
                            Text(
                                text = "No eye check-ups, hearing check-ups, appointments, or reminders scheduled for this day.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(selectedEvents, key = { it.id }) { event ->
                    ResponsiveContainer {
                        VaultCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconBadge(
                                    icon = event.type.icon,
                                    tint = event.type.color,
                                    backgroundColor = event.type.color.copy(alpha = 0.12f),
                                    size = 42.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = event.subtitle,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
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

private fun parseDate(raw: String?): LocalDate? =
    if (raw.isNullOrBlank()) null else runCatching { LocalDate.parse(raw.take(10)) }.getOrNull()
