package com.galynte.nassync

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.galynte.nassync.sync.DESTINATION_OFFLINE
import com.galynte.nassync.sync.SyncForegroundService
import com.galynte.nassync.sync.SyncSession
import com.galynte.nassync.ui.AboutScreen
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
                val alert by viewModel.alert.collectAsStateWithLifecycle()
                val testing by viewModel.testing.collectAsStateWithLifecycle()

                var pendingPlayId by remember { mutableStateOf<String?>(null) }
                var pickedUri by remember { mutableStateOf("") }
                var pickedLabel by remember { mutableStateOf("") }

                val permissionLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestMultiplePermissions(),
                ) {
                    val playId = pendingPlayId
                    pendingPlayId = null
                    if (playId != null) startSync(playId)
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

                LaunchedEffect(session.error) {
                    val error = session.error ?: return@LaunchedEffect
                    if (error == DESTINATION_OFFLINE || error == com.galynte.nassync.sync.WifiPolicy.WIFI_REQUIRED) {
                        viewModel.showAlert(error)
                    }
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
                            onOpenAbout = { nav.navigate("about") },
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
                                if (needsNotificationPermission()) {
                                    pendingPlayId = pipeline.id
                                    permissionLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
                                } else {
                                    startSync(pipeline.id)
                                }
                            },
                            onCancel = { SyncForegroundService.cancel(this@MainActivity) },
                            onDismissResult = { SyncSession.clearResult() },
                            alert = alert,
                            onDismissAlert = {
                                viewModel.clearAlert()
                                SyncSession.clearResult()
                            },
                        )
                    }
                    composable("about") {
                        AboutScreen(onBack = { nav.popBackStack() })
                    }
                    composable("settings") {
                        SettingsScreen(
                            initial = home.settings,
                            hasPassword = home.hasPassword,
                            testing = testing,
                            message = null,
                            onBack = { nav.popBackStack() },
                            onSave = { settings, password ->
                                viewModel.saveSettings(settings, password)
                            },
                            onTest = { settings, password ->
                                viewModel.testConnection(settings, password)
                            },
                            alert = alert,
                            onDismissAlert = { viewModel.clearAlert() },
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
        val wifiBlock = viewModel.wifiBlockReason()
        if (wifiBlock != null) {
            viewModel.showAlert(wifiBlock)
            return
        }
        SyncForegroundService.start(this, pipelineId)
    }

    private fun needsNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
    }
}
