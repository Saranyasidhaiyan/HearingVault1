package com.hearingvault.app.ui.screens.eyecare

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.RemoveRedEye
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.hearingvault.app.ui.components.EmptyState
import com.hearingvault.app.ui.components.HealthcareHeroCard
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.SectionHeader
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.CareViewModel
import com.hearingvault.app.util.AudiogramUtils

/**
 * Eye Care tab showcasing vision wellness, stored prescriptions/reports,
 * and quick navigation to Appointments & Reports.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EyeCareScreen(
    careViewModel: CareViewModel,
    onOpenReports: () -> Unit,
    onOpenAppointments: () -> Unit,
) {
    val state by careViewModel.uiState.collectAsState()
    val eyeDocs = state.documents.filter {
        it.docType == "prescription" || it.docType == "lab_report" || it.title.contains("eye", ignoreCase = true)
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
                        text = "Eye Care",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Vision exams, prescriptions & reminders",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background,
            ),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ResponsiveContainer {
                    HealthcareHeroCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = PureWhite,
                                )
                                Text(
                                    text = "VISION WELLNESS HUB",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LightBlueSoft,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = "Keep your prescriptions & eye exams organized",
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                            )
                            Text(
                                text = "${eyeDocs.size} prescription / vision report(s) stored in your vault.",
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
                        Button(
                            onClick = onOpenReports,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.Description, contentDescription = null)
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text("Reports")
                        }
                        Button(
                            onClick = onOpenAppointments,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Rounded.EventAvailable, contentDescription = null)
                            Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                            Text("Visits")
                        }
                    }
                }
            }

            item {
                ResponsiveContainer {
                    SectionHeader(title = "Eye Care Records")
                }
            }

            if (eyeDocs.isEmpty()) {
                item {
                    ResponsiveContainer {
                        VaultCard {
                            EmptyState(
                                icon = Icons.Rounded.RemoveRedEye,
                                title = "No eye care reports yet",
                                subtitle = "Upload prescriptions or optometrist visit notes in the Reports tab.",
                                actionLabel = "Open Reports",
                                onAction = onOpenReports,
                            )
                        }
                    }
                }
            } else {
                items(eyeDocs, key = { it.id }) { doc ->
                    ResponsiveContainer {
                        VaultCard(onClick = onOpenReports) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconBadge(
                                    icon = Icons.Rounded.Description,
                                    tint = SkyBlue,
                                    backgroundColor = LightBlueSoft,
                                    size = 42.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        text = "${AudiogramUtils.docTypeLabel(doc.docType)} • ${doc.documentDate}",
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
