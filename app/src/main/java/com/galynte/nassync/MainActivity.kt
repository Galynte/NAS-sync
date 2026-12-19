package com.galynte.nassync

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.galynte.nassync.sync.SyncForegroundService
import com.galynte.nassync.sync.SyncSession
import com.galynte.nassync.ui.HomeScreen
import com.galynte.nassync.ui.NasSyncTheme
import com.galynte.nassync.ui.NasSyncViewModel
import com.galynte.nassync.ui.PipelineEditorScreen
import com.galynte.nassync.ui.SettingsScreen

class MainActivity : ComponentActivity() {
    private val viewModel: NasSyncViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NasSyncTheme {
                val nav = rememberNavController()
                val home by viewModel.home.collectAsStateWithLifecycle()
                val session by viewModel.session.collectAsStateWithLifecycle()
                val message by viewModel.message.collectAsStateWithLifecycle()
                val testing by viewModel.testing.collectAsStateWithLifecycle()

                var pendingPlayId by remember { mutableStateOf<String?>(null) }
                var pickedUri by remember { mutableStateOf("") }
                var pickedLabel by remember { mutableStateOf("") }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    viewModel.refresh()
                    val playId = pendingPlayId
                    pendingPlayId = null
                    if (playId != null && !viewModel.wifiPermissionNeeded()) {
                        startSync(playId)
                    } else if (playId != null) {
                        Toast.makeText(this, "Wi-Fi name permission is required to sync.", Toast.LENGTH_LONG).show()
                    }
                }

                val folderLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.OpenDocumentTree(),
                ) { uri: Uri? ->
                    if (uri == null) return@rememberLauncherForActivityResult
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    contentResolver.takePersistableUriPermission(uri, flags)
                    pickedUri = uri.toString()
                    pickedLabel = viewModel.folderLabel(uri)
                }

                LaunchedEffect(message) {
                    val text = message ?: return@LaunchedEffect
                    Toast.makeText(this@MainActivity, text, Toast.LENGTH_LONG).show()
                    viewModel.clearMessage()
                }

                LaunchedEffect(Unit) {
                    viewModel.refresh()
                }

                NavHost(navController = nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            home = home,
                            session = session,
                            onOpenSettings = {
                                viewModel.refresh()
                                nav.navigate("settings")
                            },
                            onNewPipeline = {
                                pickedUri = ""
                                pickedLabel = ""
                                nav.navigate("pipeline/new")
                            },
                            onEditPipeline = { id ->
                                pickedUri = ""
                                pickedLabel = ""
                                nav.navigate("pipeline/$id")
                            },
                            onPlay = { pipeline ->
                                viewModel.refresh()
                                if (viewModel.wifiPermissionNeeded()) {
                                    pendingPlayId = pipeline.id
                                    permissionLauncher.launch(requiredPermissions())
                                } else {
                                    startSync(pipeline.id)
                                }
                            },
                            onCancel = { SyncForegroundService.cancel(this@MainActivity) },
                            onDismissResult = { SyncSession.clearResult() },
                        )
                    }
                    composable("settings") {
                        SettingsScreen(
                            initial = home.settings,
                            hasPassword = home.hasPassword,
                            currentSsid = home.wifi.ssid,
                            testing = testing,
                            message = null,
                            onBack = { nav.popBackStack() },
                            onUseCurrentWifi = {
                                if (viewModel.wifiPermissionNeeded()) {
                                    permissionLauncher.launch(viewModel.wifiPermissions())
                                    null
                                } else {
                                    viewModel.refresh()
                                    viewModel.home.value.wifi.ssid
                                }
                            },
                            onSave = { settings, password ->
                                viewModel.saveSettings(settings, password)
                            },
                            onTest = { settings, password ->
                                if (viewModel.wifiPermissionNeeded()) {
                                    permissionLauncher.launch(viewModel.wifiPermissions())
                                } else {
                                    viewModel.testConnection(settings, password)
                                }
                            },
                        )
                    }
                    composable("pipeline/new") {
                        PipelineEditorScreen(
                            initial = remember { viewModel.newPipeline() },
                            isNew = true,
                            onBack = { nav.popBackStack() },
                            onPickFolder = { folderLauncher.launch(null) },
                            pickedLabel = pickedLabel,
                            pickedUri = pickedUri,
                            onSave = { pipeline ->
                                viewModel.savePipeline(pipeline)
                                if (pipeline.name.isNotBlank() && pipeline.localTreeUri.isNotBlank()) {
                                    nav.popBackStack()
                                }
                            },
                            onDelete = null,
                        )
                    }
                    composable(
                        route = "pipeline/{id}",
                        arguments = listOf(navArgument("id") { type = NavType.StringType }),
                    ) { entry ->
                        val id = entry.arguments?.getString("id").orEmpty()
                        val pipeline = remember(id) { viewModel.pipeline(id) }
                        if (pipeline == null) {
                            LaunchedEffect(id) { nav.popBackStack() }
                        } else {
                            PipelineEditorScreen(
                                initial = pipeline,
                                isNew = false,
                                onBack = { nav.popBackStack() },
                                onPickFolder = { folderLauncher.launch(null) },
                                pickedLabel = pickedLabel,
                                pickedUri = pickedUri,
                                onSave = { updated ->
                                    viewModel.savePipeline(updated)
                                    if (updated.name.isNotBlank() && updated.localTreeUri.isNotBlank()) {
                                        nav.popBackStack()
                                    }
                                },
                                onDelete = {
                                    viewModel.deletePipeline(pipeline.id)
                                    nav.popBackStack()
                                },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refresh()
    }

    private fun startSync(pipelineId: String) {
        val home = viewModel.home.value
        if (!home.settings.isConfigured || !home.hasPassword) {
            Toast.makeText(this, "Save NAS settings and the password first.", Toast.LENGTH_LONG).show()
            return
        }
        if (SyncSession.state.value.running) {
            Toast.makeText(this, "A sync is already running.", Toast.LENGTH_SHORT).show()
            return
        }
        when (val wifi = com.galynte.nassync.sync.WifiReader(this).check(home.settings.wifiSsid)) {
            is com.galynte.nassync.sync.WifiCheck.Blocked -> {
                Toast.makeText(this, wifi.reason, Toast.LENGTH_LONG).show()
                return
            }
            com.galynte.nassync.sync.WifiCheck.Allowed -> Unit
        }
        SyncForegroundService.start(this, pipelineId)
    }

    private fun requiredPermissions(): Array<String> {
        val permissions = viewModel.wifiPermissions().toMutableList()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions += Manifest.permission.POST_NOTIFICATIONS
        }
        return permissions.toTypedArray()
    }
}
