package com.galynte.nassync.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.galynte.nassync.R
import com.galynte.nassync.data.NasSettings
import com.galynte.nassync.data.SyncPipeline
import com.galynte.nassync.sync.SyncSessionState
import com.galynte.nassync.sync.WifiPolicy
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    home: HomeState,
    session: SyncSessionState,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    onNewPipeline: () -> Unit,
    onEditPipeline: (String) -> Unit,
    onPlay: (SyncPipeline) -> Unit,
    onCancel: () -> Unit,
    onDismissResult: () -> Unit,
    alert: String? = null,
    onDismissAlert: () -> Unit = {},
) {
    val wifiCheck = WifiPolicy.evaluate(home.wifi.onWifi)
    val wifiLine = when {
        !home.settings.isConfigured || !home.hasPassword -> "Set up the NAS before the first sync."
        home.wifi.onWifi -> "Connected to Wi-Fi"
        else -> "Not on Wi-Fi"
    }

    if (!alert.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismissAlert,
            title = { Text(if (alert == com.galynte.nassync.sync.DESTINATION_OFFLINE) "Destination offline" else "Wi-Fi required") },
            text = { Text(alert) },
            confirmButton = {
                TextButton(onClick = onDismissAlert) { Text("OK") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painter = painterResource(R.drawable.nas_sync_logo),
                            contentDescription = "NAS-Sync logo",
                            modifier = Modifier
                                .height(32.dp)
                                .padding(end = 10.dp),
                        )
                        Text("NAS Sync")
                    }
                },
                actions = {
                    Box {
                        var menuOpen by remember { mutableStateOf(false) }
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("NAS Settings") },
                                onClick = {
                                    menuOpen = false
                                    onOpenSettings()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("About") },
                                onClick = {
                                    menuOpen = false
                                    onOpenAbout()
                                },
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            Text(
                text = "One-way copy from this phone to your Samba share.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            StatusCard(
                title = if (home.settings.isConfigured) "${home.settings.host} / ${home.settings.share}" else "NAS not configured",
                body = wifiLine,
                detail = when (wifiCheck) {
                    is com.galynte.nassync.sync.WifiCheck.Allowed -> "Ready. Sync runs only on Wi-Fi."
                    is com.galynte.nassync.sync.WifiCheck.Blocked -> wifiCheck.reason
                },
            )
            if (session.running || session.finishedMessage != null || session.error != null) {
                Spacer(Modifier.height(12.dp))
                RunCard(session = session, onCancel = onCancel, onDismiss = onDismissResult)
            }
            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Pipelines", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onNewPipeline) { Text("New") }
            }
            if (home.pipelines.isEmpty()) {
                Text(
                    "Save a folder pipeline, then tap play whenever you want that folder copied to the NAS.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            home.pipelines.forEach { pipeline ->
                Spacer(Modifier.height(10.dp))
                PipelineCard(
                    pipeline = pipeline,
                    playEnabled = !session.running,
                    onPlay = { onPlay(pipeline) },
                    onEdit = { onEditPipeline(pipeline.id) },
                )
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun StatusCard(title: String, body: String, detail: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(body, style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(4.dp))
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun RunCard(session: SyncSessionState, onCancel: () -> Unit, onDismiss: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(
                text = if (session.running) "Syncing ${session.pipelineName}" else session.pipelineName.ifBlank { "Last sync" },
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            if (session.running) {
                val total = session.progress.filesTotal
                if (total > 0) {
                    LinearProgressIndicator(
                        progress = { session.progress.filesDone.toFloat() / total.toFloat() },
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                Spacer(Modifier.height(8.dp))
                Text(session.progress.phase)
                if (session.progress.currentFile.isNotBlank()) {
                    Text(session.progress.currentFile, style = MaterialTheme.typography.bodySmall)
                }
                Text(
                    "Uploaded ${session.progress.uploaded} · skipped ${session.progress.skipped}",
                    style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = onCancel) { Text("Cancel") }
            } else {
                Text(session.error ?: session.finishedMessage.orEmpty())
                TextButton(onClick = onDismiss) { Text("Dismiss") }
            }
        }
    }
}

@Composable
private fun PipelineCard(
    pipeline: SyncPipeline,
    playEnabled: Boolean,
    onPlay: () -> Unit,
    onEdit: () -> Unit,
) {
    Card(
        onClick = onEdit,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(pipeline.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(4.dp))
                Text(
                    "${pipeline.localFolderLabel.ifBlank { "Phone folder" }} → ${pipeline.remotePath.ifBlank { "share root" }}",
                    style = MaterialTheme.typography.bodyMedium,
                )
                val last = pipeline.lastRunSummary
                if (!last.isNullOrBlank()) {
                    val whenText = pipeline.lastRunAtMillis?.let {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(it))
                    }
                    Text(
                        listOfNotNull(whenText, last).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            FilledIconButton(onClick = onPlay, enabled = playEnabled) {
                Icon(Icons.Default.PlayArrow, contentDescription = "Run ${pipeline.name}")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    initial: NasSettings,
    hasPassword: Boolean,
    testing: Boolean,
    message: String?,
    onBack: () -> Unit,
    onSave: (NasSettings, String?) -> Unit,
    onTest: (NasSettings, String) -> Unit,
    alert: String? = null,
    onDismissAlert: () -> Unit = {},
) {
    var host by remember { mutableStateOf(initial.host) }
    var port by remember { mutableStateOf(initial.port.toString()) }
    var share by remember { mutableStateOf(initial.share) }
    var username by remember { mutableStateOf(initial.username) }
    var domain by remember { mutableStateOf(initial.domain) }
    var password by remember { mutableStateOf("") }

    fun draft(): NasSettings = NasSettings(
        host = host,
        port = port.toIntOrNull() ?: -1,
        share = share,
        username = username,
        domain = domain,
    )

    if (!alert.isNullOrBlank()) {
        AlertDialog(
            onDismissRequest = onDismissAlert,
            title = { Text(if (alert == com.galynte.nassync.sync.DESTINATION_OFFLINE) "Destination offline" else "Wi-Fi required") },
            text = { Text(alert) },
            confirmButton = {
                TextButton(onClick = onDismissAlert) { Text("OK") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("NAS Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                "Details for the destination server.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(host, { host = it }, label = { Text("NAS host or IP") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(port, { port = it.filter(Char::isDigit) }, label = { Text("Port") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(share, { share = it }, label = { Text("Samba share") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(username, { username = it }, label = { Text("Username") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(
                password,
                { password = it },
                label = { Text(if (hasPassword) "Password (leave blank to keep)" else "Password") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
            )
            OutlinedTextField(domain, { domain = it }, label = { Text("Domain (optional)") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            if (!message.isNullOrBlank()) {
                Text(message, color = MaterialTheme.colorScheme.primary)
            }
            Button(
                onClick = { onSave(draft(), password.ifEmpty { null }) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save") }
            OutlinedButton(
                onClick = { onTest(draft(), password) },
                enabled = !testing,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (testing) "Testing…" else "Test connection") }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PipelineEditorScreen(
    initial: SyncPipeline,
    isNew: Boolean,
    onBack: () -> Unit,
    onPickFolder: () -> Unit,
    pickedLabel: String,
    pickedUri: String,
    onSave: (SyncPipeline) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember { mutableStateOf(initial.name) }
    var remotePath by remember { mutableStateOf(initial.remotePath) }
    var includeSubfolders by remember { mutableStateOf(initial.includeSubfolders) }
    var mediaOnly by remember { mutableStateOf(initial.mediaOnly) }
    var skipHidden by remember { mutableStateOf(initial.skipHidden) }
    val folderLabel = pickedLabel.ifBlank { initial.localFolderLabel }
    val folderUri = pickedUri.ifBlank { initial.localTreeUri }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "New pipeline" else "Edit pipeline") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                "A pipeline remembers the phone folder and the NAS folder. Play copies new or changed files one way.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(name, { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedButton(onClick = onPickFolder, modifier = Modifier.fillMaxWidth()) {
                Text(if (folderLabel.isBlank()) "Choose phone folder" else folderLabel)
            }
            OutlinedTextField(
                remotePath,
                { remotePath = it },
                label = { Text("Folder on the share") },
                supportingText = { Text("Leave blank to use the share root. Example: Photos/Phone") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            ToggleRow("Include subfolders", includeSubfolders) { includeSubfolders = it }
            ToggleRow("Photos and videos only", mediaOnly) { mediaOnly = it }
            ToggleRow("Skip hidden files", skipHidden) { skipHidden = it }
            Text(
                "Files already on the NAS with the same size are left alone. Deleting a file on the phone does not delete it on the NAS.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    onSave(
                        initial.copy(
                            name = name,
                            localTreeUri = folderUri,
                            localFolderLabel = folderLabel,
                            remotePath = remotePath,
                            includeSubfolders = includeSubfolders,
                            mediaOnly = mediaOnly,
                            skipHidden = skipHidden,
                        ),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 12.dp),
            ) { Text("Save pipeline") }
            if (onDelete != null) {
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) { Text("Delete pipeline") }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}
