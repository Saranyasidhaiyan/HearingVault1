package com.hearingvault.app.ui.screens.audiograms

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hearingvault.app.data.model.AudiogramRequest
import com.hearingvault.app.data.model.FrequencyThresholdDto
import com.hearingvault.app.ui.components.AudiogramChart
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.SeverityBadge
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LeftEarBlue
import com.hearingvault.app.ui.theme.RightEarRed
import com.hearingvault.app.ui.viewmodel.AudiogramViewModel
import com.hearingvault.app.util.AudiogramUtils
import java.time.LocalDate
import kotlin.math.roundToInt

private val testTypes = listOf(
    "pure_tone" to "Pure-Tone",
    "screening" to "Screening",
    "speech" to "Speech",
    "home_check" to "Home Check",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AudiogramEditorScreen(
    editingId: Int?,
    viewModel: AudiogramViewModel,
    onBack: () -> Unit,
    onSaved: (Int) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    var title by remember { mutableStateOf("") }
    var testDate by remember { mutableStateOf(LocalDate.now().toString()) }
    var nextCheckupDate by remember { mutableStateOf("") }
    var clinicName by remember { mutableStateOf("") }
    var audiologistName by remember { mutableStateOf("") }
    var appointmentDetails by remember { mutableStateOf("") }
    var testType by remember { mutableStateOf("pure_tone") }
    var notes by remember { mutableStateOf("") }
    var activeEar by remember { mutableStateOf("left") }
    var localError by remember { mutableStateOf<String?>(null) }

    val leftValues = remember {
        mutableStateMapOf<Int, Int>().apply {
            AudiogramUtils.standardFrequencies.forEach { put(it, 15) }
        }
    }
    val rightValues = remember {
        mutableStateMapOf<Int, Int>().apply {
            AudiogramUtils.standardFrequencies.forEach { put(it, 15) }
        }
    }

    LaunchedEffect(editingId) {
        if (editingId != null) {
            val existing = state.selected?.takeIf { it.id == editingId }
                ?: state.items.find { it.id == editingId }
            if (existing != null) {
                title = existing.title
                testDate = existing.testDate
                nextCheckupDate = existing.nextCheckupDate ?: ""
                clinicName = existing.clinicName
                audiologistName = existing.audiologistName
                appointmentDetails = existing.appointmentDetails
                testType = existing.testType
                notes = existing.notes
                existing.thresholds.filter { it.conduction == "air" }.forEach { t ->
                    if (t.ear == "left") leftValues[t.frequencyHz] = t.thresholdDb
                    if (t.ear == "right") rightValues[t.frequencyHz] = t.thresholdDb
                }
            }
        }
    }

    val previewThresholds = remember(leftValues.toMap(), rightValues.toMap()) {
        AudiogramUtils.standardFrequencies.flatMap { freq ->
            listOf(
                FrequencyThresholdDto(ear = "left", conduction = "air", frequencyHz = freq, thresholdDb = leftValues[freq] ?: 15),
                FrequencyThresholdDto(ear = "right", conduction = "air", frequencyHz = freq, thresholdDb = rightValues[freq] ?: 15),
            )
        }
    }

    val leftPta = AudiogramUtils.computePta(leftValues)
    val rightPta = AudiogramUtils.computePta(rightValues)
    val severity = AudiogramUtils.worstSeverity(leftPta, rightPta)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (editingId == null) "New Audiogram" else "Edit Audiogram") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val displayError = localError ?: state.error
            if (displayError != null) {
                item { ResponsiveContainer { ErrorBanner(displayError) } }
            }

            item {
                ResponsiveContainer {
                    VaultCard {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("Live Audiogram Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                SeverityBadge(severity)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                Text("L PTA: ${AudiogramUtils.formatDb(leftPta)}", color = LeftEarBlue, style = MaterialTheme.typography.labelLarge)
                                Text("R PTA: ${AudiogramUtils.formatDb(rightPta)}", color = RightEarRed, style = MaterialTheme.typography.labelLarge)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            AudiogramChart(thresholds = previewThresholds, height = 210.dp)
                        }
                    }
                }
            }

            item {
                ResponsiveContainer {
                    VaultCard {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                FilterChip(
                                    selected = activeEar == "left",
                                    onClick = { activeEar = "left" },
                                    label = { Text("Left Ear (X)") },
                                    modifier = Modifier.weight(1f),
                                )
                                FilterChip(
                                    selected = activeEar == "right",
                                    onClick = { activeEar = "right" },
                                    label = { Text("Right Ear (O)") },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            val targetMap = if (activeEar == "left") leftValues else rightValues
                            val earColor = if (activeEar == "left") LeftEarBlue else RightEarRed

                            AudiogramUtils.standardFrequencies.forEach { freq ->
                                val value = targetMap[freq] ?: 15
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "$freq Hz",
                                        modifier = Modifier.width(64.dp),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                    Slider(
                                        value = value.toFloat(),
                                        onValueChange = { raw ->
                                            targetMap[freq] = ((raw / 5f).roundToInt() * 5).coerceIn(-10, 120)
                                        },
                                        valueRange = -10f..120f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = earColor,
                                            activeTrackColor = earColor,
                                        ),
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = "$value dB",
                                        modifier = Modifier.width(56.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = earColor,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                ResponsiveContainer {
                    VaultCard {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Test Details", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it; localError = null },
                                label = { Text("Title *") },
                                placeholder = { Text("Annual Hearing Check") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = testDate,
                                onValueChange = { testDate = it; localError = null },
                                label = { Text("Previous Check-Up Date (YYYY-MM-DD) *") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = nextCheckupDate,
                                onValueChange = { nextCheckupDate = it; localError = null },
                                label = { Text("Recommended Next Date (YYYY-MM-DD)") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                testTypes.forEach { (code, label) ->
                                    FilterChip(
                                        selected = testType == code,
                                        onClick = { testType = code },
                                        label = { Text(label) },
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = clinicName,
                                onValueChange = { clinicName = it },
                                label = { Text("Clinic Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = audiologistName,
                                onValueChange = { audiologistName = it },
                                label = { Text("Audiologist Name") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = appointmentDetails,
                                onValueChange = { appointmentDetails = it },
                                label = { Text("Appointment Details / Slot") },
                                placeholder = { Text("11:00 AM, Audiology Suite 2") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = notes,
                                onValueChange = { notes = it },
                                label = { Text("Clinical Notes") },
                                minLines = 3,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item {
                ResponsiveContainer {
                    Column {
                        Button(
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                if (title.isBlank()) {
                                    localError = "Please enter a title for this audiogram."
                                    return@Button
                                }
                                val validDate = runCatching { LocalDate.parse(testDate.trim()) }.isSuccess
                                if (!validDate) {
                                    localError = "Use YYYY-MM-DD format for the test date."
                                    return@Button
                                }
                                val req = AudiogramRequest(
                                    title = title.trim(),
                                    testDate = testDate.trim(),
                                    nextCheckupDate = nextCheckupDate.trim().ifBlank { null },
                                    clinicName = clinicName.trim(),
                                    audiologistName = audiologistName.trim(),
                                    appointmentDetails = appointmentDetails.trim(),
                                    testType = testType,
                                    notes = notes.trim(),
                                    thresholds = previewThresholds,
                                )
                                viewModel.saveAudiogram(editingId, req) { saved -> onSaved(saved.id) }
                            },
                            enabled = !state.isSaving,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                        ) {
                            if (state.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text(
                                    text = if (editingId == null) "Save Audiogram" else "Update Audiogram",
                                    style = MaterialTheme.typography.titleMedium,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }
                }
            }
        }
    }
}
