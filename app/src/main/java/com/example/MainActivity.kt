package com.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.analysis.SmartAdjustEngine
import com.example.overlay.FloatingOverlayService
import com.example.ui.MainViewModel
import com.example.ui.navigation.NavRoutes
import com.example.ui.screens.analysis.AnalysisScreen
import com.example.ui.screens.capture.CaptureScreen
import com.example.ui.screens.editor.LayoutEditorScreen
import com.example.ui.screens.home.HomeScreen
import com.example.ui.screens.master.MasterControlScreen
import com.example.ui.screens.sessions.CompareSessionsScreen
import com.example.ui.screens.sessions.SessionsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.theme.ClawBlack
import com.example.ui.theme.ClawLabTheme
import com.example.ui.theme.ClawRed
import com.example.ui.theme.ClawSurfaceHigh
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory((application as ClawLabApp).container)
    }

    private val pendingCaptureLayoutId = MutableStateFlow<String?>(null)
    private val pendingAnalysisSessionId = MutableStateFlow<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOverlayIntent(intent)

        setContent {
            ClawLabTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = ClawBlack) {
                    val navController = rememberNavController()
                    val layouts by viewModel.layouts.collectAsStateWithLifecycle()
                    val sessions by viewModel.sessions.collectAsStateWithLifecycle()
                    val settings by viewModel.settings.collectAsStateWithLifecycle()
                    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
                    val overlayRunning by viewModel.overlayRunning.collectAsStateWithLifecycle()
                    val shizukuState by viewModel.shizukuState.collectAsStateWithLifecycle()
                    val captureIntentId by pendingCaptureLayoutId.collectAsStateWithLifecycle()
                    val analysisIntentId by pendingAnalysisSessionId.collectAsStateWithLifecycle()

                    var showOverlayPermissionDialog by remember { mutableStateOf(false) }

                    // Jump straight to Capture screen when triggered by Floating Overlay
                    LaunchedEffect(captureIntentId, layouts) {
                        val targetId = captureIntentId
                        if (!targetId.isNullOrBlank() && layouts.any { it.id == targetId }) {
                            pendingCaptureLayoutId.value = null
                            navController.navigate(NavRoutes.capture(targetId)) {
                                launchSingleTop = true
                            }
                        }
                    }

                    // Jump straight to Locked View Analysis when saved from Floating Overlay
                    LaunchedEffect(analysisIntentId, sessions) {
                        val targetId = analysisIntentId
                        if (!targetId.isNullOrBlank() && sessions.any { it.id == targetId }) {
                            pendingAnalysisSessionId.value = null
                            navController.navigate(NavRoutes.analysis(targetId)) {
                                launchSingleTop = true
                            }
                        }
                    }

                    // Keep RecordingManager synced with selected active layout when idle
                    LaunchedEffect(layouts, settings.activeLayoutId) {
                        val target = layouts.find { it.id == settings.activeLayoutId } ?: layouts.firstOrNull()
                        if (target != null) {
                            (application as ClawLabApp).container.recordingManager.selectLayoutIfIdle(target)
                        }
                    }

                    // Authoritative route-based orientation:
                    // Keep custom layout canvas screens in landscape (sensor left/right),
                    // while the rest of the app follows the device orientation freely.
                    val backStackEntry by navController.currentBackStackEntryAsState()
                    val currentRoute = backStackEntry?.destination?.route
                    LaunchedEffect(currentRoute) {
                        val isLandscapeCanvasRoute = when (currentRoute) {
                            NavRoutes.EDITOR,
                            NavRoutes.CAPTURE,
                            NavRoutes.MASTER_CONTROL,
                            NavRoutes.ANALYSIS -> true
                            else -> false
                        }
                        requestedOrientation = if (isLandscapeCanvasRoute) {
                            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        } else {
                            ActivityInfo.SCREEN_ORIENTATION_FULL_USER
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = NavRoutes.HOME
                    ) {
                        composable(NavRoutes.HOME) {
                            HomeScreen(
                                layouts = layouts,
                                sessions = sessions,
                                activeLayoutId = settings.activeLayoutId,
                                recordingState = recordingState,
                                overlayRunning = overlayRunning,
                                shizukuState = shizukuState,
                                onCreateLayout = { navController.navigate(NavRoutes.editor()) },
                                onEditLayout = { id -> navController.navigate(NavRoutes.editor(id)) },
                                onDeleteLayout = { id -> viewModel.deleteLayout(id) },
                                onSelectActiveLayout = { layout -> viewModel.selectActiveLayout(layout) },
                                onStartPractice = { id -> navController.navigate(NavRoutes.capture(id)) },
                                onMasterControl = { id -> navController.navigate(NavRoutes.masterControl(id, smartAdjust = false)) },
                                onSmartAdjustCreator = { id -> navController.navigate(NavRoutes.masterControl(id, smartAdjust = true)) },
                                onViewAnalysis = { navController.navigate(NavRoutes.SESSIONS) },
                                onOpenSession = { sessionId -> navController.navigate(NavRoutes.analysis(sessionId)) },
                                onToggleFloatingPanel = {
                                    if (overlayRunning) {
                                        FloatingOverlayService.stop(this@MainActivity)
                                    } else if (FloatingOverlayService.canDrawOverlays(this@MainActivity)) {
                                        val active = layouts.find { it.id == settings.activeLayoutId } ?: layouts.firstOrNull()
                                        if (active != null) viewModel.selectActiveLayout(active)
                                        FloatingOverlayService.start(this@MainActivity)
                                    } else {
                                        showOverlayPermissionDialog = true
                                    }
                                },
                                onOpenSettings = { navController.navigate(NavRoutes.SETTINGS) }
                            )
                        }

                        composable(
                            route = NavRoutes.EDITOR,
                            arguments = listOf(
                                navArgument("layoutId") {
                                    type = NavType.StringType
                                    nullable = true
                                    defaultValue = null
                                }
                            )
                        ) { entry ->
                            val layoutId = entry.arguments?.getString("layoutId")
                            val existing = remember(layoutId, layouts) {
                                layoutId?.let { id -> layouts.find { it.id == id } }
                            }
                            LayoutEditorScreen(
                                existingLayout = existing,
                                settings = settings,
                                onSaveLayout = { model ->
                                    viewModel.saveLayout(model) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = NavRoutes.CAPTURE,
                            arguments = listOf(
                                navArgument("layoutId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val layoutId = entry.arguments?.getString("layoutId").orEmpty()
                            val layout = remember(layoutId, layouts) {
                                layouts.find { it.id == layoutId }
                            }
                            if (layout != null) {
                                CaptureScreen(
                                    layout = layout,
                                    recordingState = recordingState,
                                    settings = settings,
                                    onStart = { viewModel.startRecording(it) },
                                    onStop = { viewModel.stopRecording() },
                                    onTapRecorded = { x, y -> viewModel.recordTap(x, y) },
                                    onSaveSession = { name, w, h ->
                                        viewModel.saveRecordingSession(name, w, h) { saved ->
                                            navController.navigate(NavRoutes.analysis(saved.id)) {
                                                popUpTo(NavRoutes.HOME)
                                            }
                                        }
                                    },
                                    onDiscardAndClose = {
                                        viewModel.discardRecording()
                                        navController.popBackStack()
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(
                            route = NavRoutes.MASTER_CONTROL,
                            arguments = listOf(
                                navArgument("layoutId") { type = NavType.StringType },
                                navArgument("smartAdjust") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { entry ->
                            val layoutId = entry.arguments?.getString("layoutId").orEmpty()
                            val smartAdjust = entry.arguments?.getBoolean("smartAdjust") ?: false
                            val layout = remember(layoutId, layouts) {
                                layouts.find { it.id == layoutId }
                            }
                            val previousMasterSessions = remember(layoutId, sessions) {
                                SmartAdjustEngine.filterPreviousMasterSessions(sessions, layoutId)
                            }
                            if (layout != null) {
                                MasterControlScreen(
                                    layout = layout,
                                    settings = settings,
                                    smartAdjustMode = smartAdjust,
                                    previousMasterSessions = previousMasterSessions,
                                    onSaveAsAnalysis = { clicks, durationMs, w, h ->
                                        viewModel.saveMasterDrillSession(
                                            layout = layout,
                                            clicks = clicks,
                                            durationMs = durationMs,
                                            screenWidthPx = w,
                                            screenHeightPx = h
                                        ) { saved ->
                                            navController.navigate(NavRoutes.analysis(saved.id)) {
                                                popUpTo(NavRoutes.HOME)
                                            }
                                        }
                                    },
                                    onCreateSmartLayout = { newLayout, clicks, durationMs, w, h ->
                                        viewModel.saveSmartAdjustedLayout(
                                            newLayout = newLayout,
                                            sourceLayout = layout,
                                            currentClicks = clicks,
                                            durationMs = durationMs,
                                            screenWidthPx = w,
                                            screenHeightPx = h
                                        ) { savedLayout ->
                                            navController.navigate(NavRoutes.editor(savedLayout.id)) {
                                                popUpTo(NavRoutes.HOME)
                                            }
                                        }
                                    },
                                    onAutoCreateSmartLayout = { newLayout, clicks, durationMs, w, h, onSaved ->
                                        viewModel.saveSmartAdjustedLayout(
                                            newLayout = newLayout,
                                            sourceLayout = layout,
                                            currentClicks = clicks,
                                            durationMs = durationMs,
                                            screenWidthPx = w,
                                            screenHeightPx = h,
                                            onSaved = onSaved
                                        )
                                    },
                                    onOpenLayoutInEditor = { savedId ->
                                        navController.navigate(NavRoutes.editor(savedId)) {
                                            popUpTo(NavRoutes.HOME)
                                        }
                                    },
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(NavRoutes.SESSIONS) {
                            SessionsScreen(
                                sessions = sessions,
                                layouts = layouts,
                                onOpenSession = { id -> navController.navigate(NavRoutes.analysis(id)) },
                                onDeleteSession = { id -> viewModel.deleteSession(id) },
                                onCompareSessions = { a, b -> navController.navigate(NavRoutes.compare(a, b)) },
                                onEditLayout = { layoutId -> navController.navigate(NavRoutes.editor(layoutId)) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = NavRoutes.ANALYSIS,
                            arguments = listOf(
                                navArgument("sessionId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val sessionId = entry.arguments?.getString("sessionId").orEmpty()
                            val session = remember(sessionId, sessions) {
                                sessions.find { it.id == sessionId }
                            }
                            if (session != null) {
                                AnalysisScreen(
                                    session = session,
                                    settings = settings,
                                    canEditSourceLayout = layouts.any { it.id == session.layoutId },
                                    onEditLayout = { id -> navController.navigate(NavRoutes.editor(id)) },
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(
                            route = NavRoutes.COMPARE,
                            arguments = listOf(
                                navArgument("sessionAId") { type = NavType.StringType },
                                navArgument("sessionBId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val aId = entry.arguments?.getString("sessionAId").orEmpty()
                            val bId = entry.arguments?.getString("sessionBId").orEmpty()
                            val sessionA = remember(aId, sessions) { sessions.find { it.id == aId } }
                            val sessionB = remember(bId, sessions) { sessions.find { it.id == bId } }
                            if (sessionA != null && sessionB != null) {
                                CompareSessionsScreen(
                                    sessionA = sessionA,
                                    sessionB = sessionB,
                                    onBack = { navController.popBackStack() }
                                )
                            } else {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            }
                        }

                        composable(NavRoutes.SETTINGS) {
                            SettingsScreen(
                                settings = settings,
                                shizukuState = shizukuState,
                                onRefreshShizuku = viewModel::refreshShizuku,
                                onRequestShizukuPermission = viewModel::requestShizukuPermission,
                                onDetectShizukuDevice = viewModel::detectShizukuTouchDevice,
                                onToggleShizukuPanelOrientation = viewModel::setShizukuPanelPortrait,
                                onDotSizeChange = viewModel::setDotSize,
                                onShowDotsLiveChange = viewModel::setShowDotsLive,
                                onShowGridChange = viewModel::setShowGrid,
                                onShowCrosshairChange = viewModel::setShowCrosshair,
                                onSnapToGridChange = viewModel::setSnapToGrid,
                                onHapticsChange = viewModel::setHaptics,
                                onBgDimChange = viewModel::setBgDim,
                                onMasterSpawnSpeedChange = viewModel::setMasterSpawnSpeedMs,
                                onMasterActiveTimeChange = viewModel::setMasterActiveTimeMs,
                                onMasterSlowStartChange = viewModel::setMasterSlowStart,
                                onAddCustomSpawnPreset = viewModel::addCustomSpawnPreset,
                                onRemoveCustomSpawnPreset = viewModel::removeCustomSpawnPreset,
                                onAddCustomActivePreset = viewModel::addCustomActivePreset,
                                onRemoveCustomActivePreset = viewModel::removeCustomActivePreset,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }

                    if (showOverlayPermissionDialog) {
                        AlertDialog(
                            onDismissRequest = { showOverlayPermissionDialog = false },
                            containerColor = ClawSurfaceHigh,
                            title = {
                                Text("Enable Floating Panel", style = MaterialTheme.typography.titleLarge, color = ClawWhite)
                            },
                            text = {
                                Text(
                                    "Grant \"Display over other apps\" so the compact ClawLab floating icon stays available. ClawLab never uses Accessibility APIs or reads touches sent to BGMI.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ClawTextSecondary
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        showOverlayPermissionDialog = false
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            val intent = Intent(
                                                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                                Uri.parse("package:$packageName")
                                            )
                                            startActivity(intent)
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed)
                                ) {
                                    Text("GRANT", style = MaterialTheme.typography.labelLarge)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showOverlayPermissionDialog = false }) {
                                    Text("CANCEL", color = ClawTextSecondary)
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleOverlayIntent(intent)
    }

    private fun handleOverlayIntent(intent: Intent?) {
        val layoutId = intent?.getStringExtra(FloatingOverlayService.EXTRA_OPEN_CAPTURE_LAYOUT_ID)
        if (!layoutId.isNullOrBlank()) {
            pendingCaptureLayoutId.value = layoutId
            intent.removeExtra(FloatingOverlayService.EXTRA_OPEN_CAPTURE_LAYOUT_ID)
        }
        val sessionId = intent?.getStringExtra(FloatingOverlayService.EXTRA_OPEN_ANALYSIS_SESSION_ID)
        if (!sessionId.isNullOrBlank()) {
            pendingAnalysisSessionId.value = sessionId
            intent.removeExtra(FloatingOverlayService.EXTRA_OPEN_ANALYSIS_SESSION_ID)
        }
    }
}
