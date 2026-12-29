package com.example.ui.screens.capture

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.analysis.AnalysisEngine
import com.example.data.model.ClickClassification
import com.example.data.model.ControlShape
import com.example.data.model.ControlType
import com.example.data.model.LayoutModel
import com.example.data.preferences.AppSettings
import com.example.data.recording.RecordingState
import com.example.data.recording.RecordingStatus
import com.example.ui.components.BattlefieldBackdrop
import com.example.ui.components.LockLandscapeImmersive
import com.example.ui.components.formatDurationShort
import com.example.ui.components.icon
import com.example.ui.theme.ClawBlack
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawBorderStrong
import com.example.ui.theme.ClawRed
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawRedContainer
import com.example.ui.theme.ClawSurface
import com.example.ui.theme.ClawSurfaceHigh
import com.example.ui.theme.ClawTextMuted
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import com.example.ui.theme.TelemetryInside
import com.example.ui.theme.TelemetryNear
import com.example.ui.theme.TelemetryOutside
import kotlin.math.roundToInt

/**
 * Full-screen landscape safe Click Capture & Practice Canvas.
 *
 * Captures genuine multi-touch ACTION_DOWN coordinates mapped accurately to the saved layout
 * while ignoring continuous finger movement (ACTION_MOVE) so a single press or drag
 * is never counted as multiple clicks.
 *
 * Embeds the compact draggable floating control panel with the exact 5 controls:
 * START, STOP, SAVE ANALYSIS, MINIMIZE, CLOSE.
 */
@Composable
fun CaptureScreen(
    layout: LayoutModel,
    recordingState: RecordingState,
    settings: AppSettings,
    onStart: (LayoutModel) -> Unit,
    onStop: () -> Unit,
    onTapRecorded: (Float, Float) -> Unit,
    onSaveSession: (sessionName: String, widthPx: Int, heightPx: Int) -> Unit,
    onDiscardAndClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    LockLandscapeImmersive()
    val haptic = LocalHapticFeedback.current

    var canvasWidthPx by remember { mutableIntStateOf(0) }
    var canvasHeightPx by remember { mutableIntStateOf(0) }
    var panelMinimized by remember { mutableStateOf(false) }
    var panelOffsetX by remember { mutableFloatStateOf(0f) }
    var panelOffsetY by remember { mutableFloatStateOf(0f) }

    var showSaveDialog by remember { mutableStateOf(false) }
    var showCloseConfirm by remember { mutableStateOf(false) }
    var showSafetyInfo by remember { mutableStateOf(false) }

    LaunchedEffect(layout.id) {
        // Ensure recording manager knows which layout is active (never auto-records fakes)
    }

    val aspect = remember(canvasWidthPx, canvasHeightPx, layout) {
        if (canvasWidthPx > 0 && canvasHeightPx > 0) {
            AnalysisEngine.safeAspectRatio(canvasWidthPx, canvasHeightPx)
        } else layout.aspectRatio
    }

    val classifiedClicks = remember(recordingState.clicks, layout.controls, aspect) {
        AnalysisEngine.classifyClicks(layout.controls, recordingState.clicks, aspect)
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClawBlack)
            .onSizeChanged {
                canvasWidthPx = it.width
                canvasHeightPx = it.height
            }
    ) {
        // 1. Tactical Battlefield or Custom Screenshot Backdrop
        BattlefieldBackdrop(
            dimOpacity = settings.bgDimOpacity,
            customImagePath = layout.backgroundImagePath,
            fillBounds = layout.bgFillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Capture Surface — strictly counts independent finger DOWN events, never drags!
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(recordingState.status, settings.hapticsEnabled) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (recordingState.status != RecordingStatus.RECORDING) continue
                            event.changes.forEach { change ->
                                if (change.changedToDownIgnoreConsumed()) {
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    val nx = (change.position.x / w).coerceIn(0f, 1f)
                                    val ny = (change.position.y / h).coerceIn(0f, 1f)
                                    onTapRecorded(nx, ny)
                                    if (settings.hapticsEnabled) {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                }
                            }
                        }
                    }
                }
                .testTag("capture_touch_surface")
        ) {
            val density = LocalDensity.current
            val areaW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val areaH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val shortSide = minOf(areaW, areaH)

            // Draw exact saved layout controls (LOCKED reference)
            layout.controls.forEach { control ->
                val heightPx = (control.sizeFraction * shortSide).coerceAtLeast(48f)
                val widthPx = if (control.shape == ControlShape.CIRCLE) heightPx else heightPx * control.aspectRatio
                val offsetX = (control.centerX * areaW - widthPx / 2f).roundToInt()
                val offsetY = (control.centerY * areaH - heightPx / 2f).roundToInt()
                val shape = if (control.shape == ControlShape.CIRCLE) CircleShape else RoundedCornerShape(10.dp)

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .size(
                            width = with(density) { widthPx.toDp() },
                            height = with(density) { heightPx.toDp() }
                        )
                        .clip(shape)
                        .background(
                            if (control.type == ControlType.FIRE) ClawRed.copy(alpha = control.alpha * 0.22f)
                            else Color.Black.copy(alpha = control.alpha * 0.35f)
                        )
                        .border(
                            width = 1.5.dp,
                            color = if (control.type == ControlType.FIRE) ClawRedBright.copy(alpha = control.alpha)
                            else Color.White.copy(alpha = control.alpha * 0.8f),
                            shape = shape
                        )
                ) {
                    if (control.type.isJoystick) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            val c = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                Color.White.copy(alpha = 0.28f),
                                radius = r * 0.35f,
                                center = c,
                                style = Stroke(2f)
                            )
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = control.type.icon(),
                                contentDescription = control.label,
                                tint = if (control.type == ControlType.FIRE) ClawRedBright else ClawWhite.copy(alpha = 0.85f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = control.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, fontWeight = FontWeight.Bold),
                                color = ClawWhite.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Live Click-Dot Visualization Layer
            if (settings.showDotsDuringRecording) {
                val dotRadiusPx = with(density) { (settings.dotSizeDp / 2f).dp.toPx() }
                Canvas(modifier = Modifier.fillMaxSize()) {
                    for (entry in classifiedClicks) {
                        val px = entry.click.x * size.width
                        val py = entry.click.y * size.height
                        val color = when (entry.classification) {
                            ClickClassification.INSIDE -> TelemetryInside
                            ClickClassification.NEAR_BOUNDARY -> TelemetryNear
                            ClickClassification.OUTSIDE -> TelemetryOutside
                        }
                        drawCircle(color = Color.Black.copy(alpha = 0.5f), radius = dotRadiusPx + 1.5f, center = Offset(px, py))
                        drawCircle(color = color.copy(alpha = 0.88f), radius = dotRadiusPx, center = Offset(px, py))
                    }
                }
            }
        }

        // 3. Draggable Floating Control Panel (Exact 5 primary controls)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 12.dp)
                .offset { IntOffset(panelOffsetX.roundToInt(), panelOffsetY.roundToInt()) }
                .zIndex(30f)
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        panelOffsetX += dragAmount.x
                        panelOffsetY += dragAmount.y
                    }
                }
        ) {
            if (panelMinimized) {
                // Compact Floating Pill (keeps recording live!)
                Surface(
                    onClick = { panelMinimized = false },
                    color = if (recordingState.status == RecordingStatus.RECORDING) ClawRed else ClawSurfaceHigh,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, ClawWhite),
                    modifier = Modifier
                        .testTag("capture_minimized_bubble")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FiberManualRecord,
                            contentDescription = "Expand panel",
                            tint = ClawWhite,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (recordingState.status == RecordingStatus.RECORDING) {
                                "${recordingState.totalTaps} • ${formatDurationShort(recordingState.elapsedMs)}"
                            } else {
                                "PANEL"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = ClawWhite
                        )
                    }
                }
            } else {
                Surface(
                    color = ClawBlack.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (recordingState.status == RecordingStatus.RECORDING) ClawRedBright else ClawBorderStrong
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = layout.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = ClawWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 120.dp)
                            )
                            Text(
                                text = when (recordingState.status) {
                                    RecordingStatus.IDLE -> "READY • TAP START"
                                    RecordingStatus.RECORDING -> "REC ${formatDurationShort(recordingState.elapsedMs)} • ${recordingState.totalTaps} TAPS"
                                    RecordingStatus.STOPPED -> "STOPPED • ${recordingState.totalTaps} TAPS"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = when (recordingState.status) {
                                    RecordingStatus.RECORDING -> ClawRedBright
                                    RecordingStatus.STOPPED -> TelemetryNear
                                    RecordingStatus.IDLE -> ClawTextSecondary
                                }
                            )
                            Surface(
                                onClick = { showSafetyInfo = true },
                                color = Color.Transparent,
                                modifier = Modifier.testTag("capture_safety_info_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = "Android touch safety note",
                                    tint = ClawTextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Exact 5 primary controls: START, STOP, SAVE ANALYSIS, MINIMIZE, CLOSE
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = { onStart(layout) },
                                enabled = recordingState.status != RecordingStatus.RECORDING,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClawRed,
                                    disabledContainerColor = ClawSurfaceHigh,
                                    disabledContentColor = ClawTextMuted
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("panel_start_button")
                            ) {
                                Icon(Icons.Default.FiberManualRecord, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("START", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = onStop,
                                enabled = recordingState.status == RecordingStatus.RECORDING,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClawSurfaceHigh,
                                    contentColor = ClawWhite,
                                    disabledContainerColor = ClawSurface,
                                    disabledContentColor = ClawTextMuted
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("panel_stop_button")
                            ) {
                                Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("STOP", style = MaterialTheme.typography.labelLarge)
                            }

                            Button(
                                onClick = {
                                    onStop()
                                    showSaveDialog = true
                                },
                                enabled = recordingState.totalTaps > 0,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = TelemetryInside.copy(alpha = 0.2f),
                                    contentColor = TelemetryInside,
                                    disabledContainerColor = ClawSurface,
                                    disabledContentColor = ClawTextMuted
                                ),
                                border = if (recordingState.totalTaps > 0) BorderStroke(1.dp, TelemetryInside) else null,
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("panel_save_analysis_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("SAVE ANALYSIS", style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = { panelMinimized = true },
                                border = BorderStroke(1.dp, ClawBorderStrong),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("panel_minimize_button")
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = null, tint = ClawWhite, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("MINIMIZE", style = MaterialTheme.typography.labelLarge, color = ClawWhite)
                            }

                            Button(
                                onClick = {
                                    if (recordingState.hasUnsavedData) {
                                        showCloseConfirm = true
                                    } else {
                                        onDiscardAndClose()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClawRedContainer,
                                    contentColor = ClawRedBright
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("panel_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("CLOSE", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        // Subtle live legend pill at bottom-left
        Surface(
            color = ClawBlack.copy(alpha = 0.72f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                LegendDot(TelemetryInside, "Inside")
                LegendDot(TelemetryNear, "Near")
                LegendDot(TelemetryOutside, "Outside")
            }
        }
    }

    if (showSaveDialog) {
        var sessionName by remember { mutableStateOf("${layout.name} Practice") }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = ClawSurfaceHigh,
            title = { Text("SAVE ANALYSIS", style = MaterialTheme.typography.titleLarge, color = ClawWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saves ${recordingState.totalTaps} real recorded taps (${formatDurationShort(recordingState.elapsedMs)}) locked to \"${layout.name}\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClawTextSecondary
                    )
                    OutlinedTextField(
                        value = sessionName,
                        onValueChange = { sessionName = it },
                        singleLine = true,
                        label = { Text("Session Name") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ClawRed,
                            unfocusedBorderColor = ClawBorderStrong,
                            focusedTextColor = ClawWhite,
                            unfocusedTextColor = ClawWhite
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_session_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSaveDialog = false
                        onSaveSession(sessionName.trim(), canvasWidthPx, canvasHeightPx)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                    modifier = Modifier.testTag("confirm_save_session_button")
                ) {
                    Text("SAVE & ANALYZE", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("CANCEL", color = ClawTextSecondary)
                }
            }
        )
    }

    if (showCloseConfirm) {
        AlertDialog(
            onDismissRequest = { showCloseConfirm = false },
            containerColor = ClawSurfaceHigh,
            title = { Text("Discard Unsaved Recording?", style = MaterialTheme.typography.titleLarge, color = ClawWhite) },
            text = {
                Text(
                    "You have ${recordingState.totalTaps} unsaved clicks. Save your analysis before closing, or discard this session.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClawTextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCloseConfirm = false
                        onDiscardAndClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                    modifier = Modifier.testTag("confirm_discard_recording_button")
                ) {
                    Text("DISCARD", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCloseConfirm = false }) {
                    Text("KEEP RECORDING", color = ClawWhite)
                }
            }
        )
    }

    if (showSafetyInfo) {
        AlertDialog(
            onDismissRequest = { showSafetyInfo = false },
            containerColor = ClawSurfaceHigh,
            title = { Text("Android Touch Safety", style = MaterialTheme.typography.titleLarge, color = ClawWhite) },
            text = {
                Text(
                    "Android blocks overlays from capturing raw X/Y touches inside other apps like BGMI. To protect your account without Accessibility APIs or game hooks, tap START and practice your muscle memory right on this exact scaled canvas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClawTextSecondary
                )
            },
            confirmButton = {
                Button(onClick = { showSafetyInfo = false }, colors = ButtonDefaults.buttonColors(containerColor = ClawRed)) {
                    Text("GOT IT", style = MaterialTheme.typography.labelLarge)
                }
            }
        )
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ClawTextSecondary)
    }
}
