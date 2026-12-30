package com.hearingvault.app.ui.screens.care

import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SurroundSound
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.hearingvault.app.data.model.ClinicalDocumentDto
import com.hearingvault.app.data.model.HearingDeviceDto
import com.hearingvault.app.data.model.HearingDeviceRequest
import com.hearingvault.app.data.model.ListeningLogDto
import com.hearingvault.app.data.model.ListeningLogRequest
import com.hearingvault.app.ui.components.EmptyState
import com.hearingvault.app.ui.components.ErrorBanner
import com.hearingvault.app.ui.components.IconBadge
import com.hearingvault.app.ui.components.LoadingState
import com.hearingvault.app.ui.components.ResponsiveContainer
import com.hearingvault.app.ui.components.VaultCard
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.SeverityMild
import com.hearingvault.app.ui.theme.SeverityNormal
import com.hearingvault.app.ui.theme.SkyBlue
import com.hearingvault.app.ui.viewmodel.CareViewModel
import com.hearingvault.app.util.AudiogramUtils
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CareScreen(viewModel: CareViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var showDeviceDialog by remember { mutableStateOf(false) }
    var editingDevice by remember { mutableStateOf<HearingDeviceDto?>(null) }
    var showLogDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<ListeningLogDto?>(null) }
    var showDocDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        "Devices" to Icons.Rounded.Headphones,
        "Logs" to Icons.Rounded.SurroundSound,
        "Reports" to Icons.Rounded.Description,
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Hearing Care") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    when (state.selectedTab) {
                        0 -> { editingDevice = null; showDeviceDialog = true }
                        1 -> { editingLog = null; showLogDialog = true }
                        2 -> showDocDialog = true
                    }
                },
                shape = RoundedCornerShape(18.dp),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add item")
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            TabRow(
                selectedTabIndex = state.selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                indicator = { tabPositions ->
                    if (state.selectedTab < tabPositions.size) {
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[state.selectedTab]),
                            color = MaterialTheme.colorScheme.secondary,
                            height = 3.dp,
                        )
                    }
                },
            ) {
                tabs.forEachIndexed { idx, (title, icon) ->
                    Tab(
                        selected = state.selectedTab == idx,
                        onClick = { viewModel.selectTab(idx) },
                        text = { Text(title, fontWeight = if (state.selectedTab == idx) FontWeight.Bold else FontWeight.Medium) },
                        icon = { Icon(icon, contentDescription = title, modifier = Modifier.size(19.dp)) },
                    )
                }
            }

            if (state.error != null) {
                ResponsiveContainer {
                    ErrorBanner(
                        message = state.error!!,
                        onRetry = { viewModel.refreshAll() },
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }

            if (state.isLoading && state.devices.isEmpty() && state.logs.isEmpty() && state.documents.isEmpty()) {
                LoadingState("Loading your hearing care records...")
            } else {
                when (state.selectedTab) {
                    0 -> DevicesTab(
                        devices = state.devices,
                        onAdd = { editingDevice = null; showDeviceDialog = true },
                        onEdit = { editingDevice = it; showDeviceDialog = true },
                        onDelete = { viewModel.deleteDevice(it.id) },
                    )
                    1 -> LogsTab(
                        logs = state.logs,
                        onAdd = { editingLog = null; showLogDialog = true },
                        onEdit = { editingLog = it; showLogDialog = true },
                        onDelete = { viewModel.deleteLog(it.id) },
                    )
                    2 -> DocumentsTab(
                        documents = state.documents,
                        onAdd = { showDocDialog = true },
                        onOpen = { doc ->
                            viewModel.downloadDocument(doc) { file ->
                                openFileWithIntent(context, file)
                            }
                        },
                        onDelete = { viewModel.deleteDocument(it.id) },
                    )
                }
            }
        }
    }

    if (showDeviceDialog) {
        DeviceFormDialog(
            initial = editingDevice,
            isSaving = state.isSaving,
            onDismiss = { showDeviceDialog = false },
            onSave = { req ->
                viewModel.saveDevice(editingDevice?.id, req) { showDeviceDialog = false }
            },
        )
    }

    if (showLogDialog) {
        LogFormDialog(
            initial = editingLog,
            isSaving = state.isSaving,
            onDismiss = { showLogDialog = false },
            onSave = { req ->
                viewModel.saveLog(editingLog?.id, req) { showLogDialog = false }
            },
        )
    }

    if (showDocDialog) {
        DocumentUploadDialog(
            isSaving = state.isSaving,
            onDismiss = { showDocDialog = false },
            onUpload = { title, docType, date, notes, uri ->
                viewModel.uploadDocument(title, docType, date, notes, uri) {
                    showDocDialog = false
                }
            },
        )
    }
}

@Composable
private fun DevicesTab(
    devices: List<HearingDeviceDto>,
    onAdd: () -> Unit,
    onEdit: (HearingDeviceDto) -> Unit,
    onDelete: (HearingDeviceDto) -> Unit,
) {
    if (devices.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Headphones,
            title = "No hearing devices",
            subtitle = "Track hearing aids, cochlear implants, or custom earplugs with warranty alerts.",
            actionLabel = "Add Device",
            onAction = onAdd,
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(devices, key = { it.id }) { dev ->
            ResponsiveContainer {
                VaultCard(onClick = { onEdit(dev) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        IconBadge(
                            icon = Icons.Rounded.Headphones,
                            tint = if (dev.isActive) NavyPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            backgroundColor = LightBlueSoft,
                            size = 44.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(dev.name, style = MaterialTheme.typography.titleMedium)
                            val brand = listOf(dev.manufacturer, dev.modelName).filter { it.isNotBlank() }.joinToString(" ")
                            if (brand.isNotBlank()) {
                                Text(brand, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${AudiogramUtils.deviceTypeLabel(dev.deviceType)} • ${dev.earSide.replaceFirstChar { it.uppercase() }}" +
                                    if (dev.warrantyExpiry != null) " • Warranty ${dev.warrantyExpiry}" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (dev.isActive) SkyBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                        IconButton(onClick = { onDelete(dev) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete device")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LogsTab(
    logs: List<ListeningLogDto>,
    onAdd: () -> Unit,
    onEdit: (ListeningLogDto) -> Unit,
    onDelete: (ListeningLogDto) -> Unit,
) {
    if (logs.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.SurroundSound,
            title = "No listening logs yet",
            subtitle = "Record noisy environments, ear protection usage, and tinnitus scores.",
            actionLabel = "Log Exposure",
            onAction = onAdd,
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(logs, key = { it.id }) { log ->
            ResponsiveContainer {
                VaultCard(onClick = { onEdit(log) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        IconBadge(
                            icon = if (log.earProtectionUsed) Icons.Rounded.Shield else Icons.Rounded.SurroundSound,
                            tint = if (log.earProtectionUsed) SeverityNormal else SkyBlue,
                            backgroundColor = if (log.earProtectionUsed) SeverityNormal.copy(alpha = 0.12f) else LightBlueSoft,
                            size = 44.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AudiogramUtils.environmentLabel(log.environment),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = buildString {
                                    append(log.logDate)
                                    append(" • ${log.durationMinutes} min")
                                    if (log.estimatedDb != null) append(" • ~${log.estimatedDb} dB")
                                    append(" • Tinnitus ${log.tinnitusLevel}/10")
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (log.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(log.notes, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        IconButton(onClick = { onDelete(log) }) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete log")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentsTab(
    documents: List<ClinicalDocumentDto>,
    onAdd: () -> Unit,
    onOpen: (ClinicalDocumentDto) -> Unit,
    onDelete: (ClinicalDocumentDto) -> Unit,
) {
    if (documents.isEmpty()) {
        EmptyState(
            icon = Icons.Rounded.Description,
            title = "No clinical documents",
            subtitle = "Upload PDF audiogram reports, prescriptions, or warranty cards securely.",
            actionLabel = "Upload Document",
            onAction = onAdd,
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(documents, key = { it.id }) { doc ->
            ResponsiveContainer {
                VaultCard(onClick = { onOpen(doc) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(
                            icon = Icons.Rounded.Description,
                            tint = SkyBlue,
                            backgroundColor = LightBlueSoft,
                            size = 44.dp,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(doc.title, style = MaterialTheme.typography.titleMedium)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = "${AudiogramUtils.docTypeLabel(doc.docType)} • ${doc.documentDate} • ${AudiogramUtils.formatFileSize(doc.fileSizeBytes)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (doc.originalFilename.isNotBlank()) {
                                Text(
                                    text = doc.originalFilename,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkyBlue,
                                )
                            }
                        }
                        Row {
                            IconButton(onClick = { onOpen(doc) }) {
                                Icon(Icons.Rounded.Download, contentDescription = "Open document", tint = NavyPrimary)
                            }
                            IconButton(onClick = { onDelete(doc) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete document")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeviceFormDialog(
    initial: HearingDeviceDto?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (HearingDeviceRequest) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var manufacturer by remember { mutableStateOf(initial?.manufacturer ?: "") }
    var modelName by remember { mutableStateOf(initial?.modelName ?: "") }
    var deviceType by remember { mutableStateOf(initial?.deviceType ?: "ric") }
    var earSide by remember { mutableStateOf(initial?.earSide ?: "bilateral") }
    var serial by remember { mutableStateOf(initial?.serialNumber ?: "") }
    var warranty by remember { mutableStateOf(initial?.warrantyExpiry ?: "") }
    var isActive by remember { mutableStateOf(initial?.isActive ?: true) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(if (initial == null) "Add Device" else "Edit Device") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Device Name *") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = manufacturer, onValueChange = { manufacturer = it }, label = { Text("Manufacturer") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = modelName, onValueChange = { modelName = it }, label = { Text("Model") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("ric" to "RIC", "bte" to "BTE", "earplugs" to "Earplugs").forEach { (c, l) ->
                        FilterChip(selected = deviceType == c, onClick = { deviceType = c }, label = { Text(l) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("left" to "Left", "right" to "Right", "bilateral" to "Both").forEach { (c, l) ->
                        FilterChip(selected = earSide == c, onClick = { earSide = c }, label = { Text(l) })
                    }
                }
                OutlinedTextField(value = serial, onValueChange = { serial = it }, label = { Text("Serial Number") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = warranty, onValueChange = { warranty = it }, label = { Text("Warranty Expiry (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isActive, onCheckedChange = { isActive = it })
                    Text("Currently in use")
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving && name.isNotBlank(),
                onClick = {
                    onSave(
                        HearingDeviceRequest(
                            name = name.trim(),
                            manufacturer = manufacturer.trim(),
                            modelName = modelName.trim(),
                            deviceType = deviceType,
                            earSide = earSide,
                            serialNumber = serial.trim(),
                            warrantyExpiry = warranty.trim().ifBlank { null },
                            isActive = isActive,
                            notes = notes.trim(),
                        )
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun LogFormDialog(
    initial: ListeningLogDto?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ListeningLogRequest) -> Unit,
) {
    var logDate by remember { mutableStateOf(initial?.logDate ?: LocalDate.now().toString()) }
    var env by remember { mutableStateOf(initial?.environment ?: "headphones") }
    var duration by remember { mutableStateOf((initial?.durationMinutes ?: 60).toString()) }
    var estimatedDb by remember { mutableStateOf(initial?.estimatedDb?.toString() ?: "75") }
    var protected by remember { mutableStateOf(initial?.earProtectionUsed ?: false) }
    var tinnitus by remember { mutableIntStateOf(initial?.tinnitusLevel ?: 0) }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text(if (initial == null) "Log Listening Session" else "Edit Listening Log") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = logDate, onValueChange = { logDate = it }, label = { Text("Date (YYYY-MM-DD) *") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("headphones" to "Audio", "concert" to "Concert", "traffic" to "Traffic").forEach { (c, l) ->
                        FilterChip(selected = env == c, onClick = { env = c }, label = { Text(l) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("workplace" to "Work", "home" to "Home", "clinic" to "Clinic").forEach { (c, l) ->
                        FilterChip(selected = env == c, onClick = { env = c }, label = { Text(l) })
                    }
                }
                OutlinedTextField(
                    value = duration,
                    onValueChange = { duration = it.filter(Char::isDigit) },
                    label = { Text("Duration (minutes) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                OutlinedTextField(
                    value = estimatedDb,
                    onValueChange = { estimatedDb = it.filter(Char::isDigit) },
                    label = { Text("Estimated Level (dB)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = protected, onCheckedChange = { protected = it })
                    Text("Wore ear protection")
                }
                Text(
                    text = "Tinnitus level: $tinnitus / 10",
                    style = MaterialTheme.typography.labelLarge,
                    color = if (tinnitus >= 6) SeverityMild else Color.Unspecified,
                    fontWeight = FontWeight.Medium,
                )
                Slider(
                    value = tinnitus.toFloat(),
                    onValueChange = { tinnitus = it.roundToInt().coerceIn(0, 10) },
                    valueRange = 0f..10f,
                    steps = 9,
                )
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes / Symptoms") }, shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving && (duration.toIntOrNull() ?: 0) > 0,
                onClick = {
                    onSave(
                        ListeningLogRequest(
                            logDate = logDate.trim(),
                            environment = env,
                            durationMinutes = duration.toIntOrNull() ?: 60,
                            estimatedDb = estimatedDb.toIntOrNull(),
                            earProtectionUsed = protected,
                            tinnitusLevel = tinnitus,
                            notes = notes.trim(),
                        )
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DocumentUploadDialog(
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onUpload: (String, String, String, String, Uri) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var docType by remember { mutableStateOf("audiogram_pdf") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var notes by remember { mutableStateOf("") }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) pickedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        title = { Text("Upload Clinical Document") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Document Date (YYYY-MM-DD)") }, singleLine = true, shape = RoundedCornerShape(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("audiogram_pdf" to "Report", "prescription" to "Rx", "warranty" to "Warranty").forEach { (c, l) ->
                        FilterChip(selected = docType == c, onClick = { docType = c }, label = { Text(l) })
                    }
                }
                OutlinedButton(
                    onClick = { launcher.launch(arrayOf("application/pdf", "image/*")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (pickedUri == null) "Choose PDF or Image *" else "File Selected ✓")
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, shape = RoundedCornerShape(14.dp))
            }
        },
        confirmButton = {
            Button(
                shape = RoundedCornerShape(12.dp),
                enabled = !isSaving && title.isNotBlank() && pickedUri != null,
                onClick = {
                    pickedUri?.let { onUpload(title.trim(), docType, date.trim(), notes.trim(), it) }
                },
            ) { Text(if (isSaving) "Uploading..." else "Upload") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

private fun openFileWithIntent(context: android.content.Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val ext = file.extension.lowercase()
    val mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "application/octet-stream"
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Open document")) }
}
