package com.example.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.LayoutModel
import com.example.data.recording.RecordingState
import com.example.data.recording.RecordingStatus
import com.example.shizuku.ShizukuStatus
import com.example.shizuku.ShizukuUiState
import com.example.ui.components.LayoutMiniPreview
import com.example.ui.components.formatDurationShort
import com.example.ui.theme.ClawBlack
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawRed
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawRedContainer
import com.example.ui.theme.ClawSurface
import com.example.ui.theme.ClawSurfaceHigh
import com.example.ui.theme.ClawTextMuted
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import com.example.ui.theme.TelemetryInside
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    layouts: List<LayoutModel>,
    sessions: List<AnalysisSessionModel>,
    activeLayoutId: String?,
    recordingState: RecordingState,
    overlayRunning: Boolean,
    shizukuState: ShizukuUiState,
    onCreateLayout: () -> Unit,
    onEditLayout: (String) -> Unit,
    onDeleteLayout: (String) -> Unit,
    onSelectActiveLayout: (LayoutModel) -> Unit,
    onStartPractice: (String) -> Unit,
    onMasterControl: (String) -> Unit,
    onSmartAdjustCreator: (String) -> Unit,
    onViewAnalysis: () -> Unit,
    onOpenSession: (String) -> Unit,
    onToggleFloatingPanel: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var layoutToDelete by remember { mutableStateOf<LayoutModel?>(null) }
    val selectedLayout = remember(layouts, activeLayoutId) {
        layouts.find { it.id == activeLayoutId } ?: layouts.firstOrNull()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClawBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top Brand Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, ClawRed.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                        ) {
                            Image(
                                painter = painterResource(R.drawable.clawlab_icon_fg_1798473399913),
                                contentDescription = "ClawLab logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = ClawWhite, fontWeight = FontWeight.Bold)) {
                                        append("CLAWLAB ")
                                    }
                                    withStyle(
                                        SpanStyle(
                                            color = ClawRedBright,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp
                                        )
                                    ) {
                                        append("by magisk_vivek")
                                    }
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("home_brand_title")
                            )
                            Text(
                                text = stringResource(R.string.tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = ClawTextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = ClawWhite,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Hero Card with custom generated carbon-grid art
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_home_hero_1798473402188)
                } else null

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, ClawBorder, RoundedCornerShape(16.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_home_hero_1798473402188,
                        contentDescription = "ClawLab tactical header background",
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        ClawBlack.copy(alpha = 0.88f),
                                        ClawBlack.copy(alpha = 0.55f),
                                        ClawRedContainer.copy(alpha = 0.25f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ClawRedContainer.copy(alpha = 0.9f))
                                .border(1.dp, ClawRed.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = ClawRedBright,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "ACCOUNT-SAFE • NO ACCESSIBILITY API",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClawWhite
                            )
                        }

                        Text(
                            text = "DIAL IN YOUR\nCLAW PRECISION",
                            style = MaterialTheme.typography.headlineLarge,
                            color = ClawWhite
                        )

                        Text(
                            text = "Build your exact HUD layout, record real tap coordinates, and inspect click-center drift with zero guesswork.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawTextSecondary
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onCreateLayout,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClawRed,
                                    contentColor = ClawWhite
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_create_layout_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "CREATE LAYOUT",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }

                            OutlinedButton(
                                onClick = onViewAnalysis,
                                border = BorderStroke(1.dp, ClawBorder.copy(alpha = 0.9f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ClawSurface.copy(alpha = 0.85f),
                                    contentColor = ClawWhite
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_view_analysis_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Analytics,
                                    contentDescription = null,
                                    tint = ClawRedBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "VIEW ANALYSIS",
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Floating Control Panel & Active Recording Bar
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ClawSurface),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (recordingState.status == RecordingStatus.RECORDING || overlayRunning) {
                            ClawRed.copy(alpha = 0.7f)
                        } else ClawBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (overlayRunning || recordingState.status == RecordingStatus.RECORDING)
                                            ClawRedContainer else ClawSurfaceHigh
                                    )
                            ) {
                                Icon(
                                    imageVector = if (recordingState.status == RecordingStatus.RECORDING)
                                        Icons.Default.FiberManualRecord else Icons.Default.PictureInPictureAlt,
                                    contentDescription = null,
                                    tint = if (overlayRunning || recordingState.status == RecordingStatus.RECORDING)
                                        ClawRedBright else ClawTextSecondary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = when {
                                        recordingState.status == RecordingStatus.RECORDING ->
                                            "RECORDING • ${formatDurationShort(recordingState.elapsedMs)}"
                                        overlayRunning -> "FLOATING PANEL ACTIVE"
                                        else -> "FLOATING CONTROL PANEL"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (recordingState.status == RecordingStatus.RECORDING) ClawRedBright else ClawWhite
                                )
                                Text(
                                    text = when {
                                        recordingState.status == RecordingStatus.RECORDING ->
                                            "${recordingState.totalTaps} taps captured on ${recordingState.layout?.name ?: "layout"}"
                                        shizukuState.isReadyOrListening ->
                                            "Shizuku LIVE READY • ${selectedLayout?.name ?: "Select layout"}"
                                        selectedLayout != null ->
                                            "Target: ${selectedLayout.name} (Link Shizuku in Settings)"
                                        else -> "Create a layout first to monitor taps"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (shizukuState.isReadyOrListening) TelemetryInside else ClawTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Button(
                            onClick = onToggleFloatingPanel,
                            enabled = selectedLayout != null || overlayRunning,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (overlayRunning) ClawSurfaceHigh else ClawRed,
                                contentColor = ClawWhite,
                                disabledContainerColor = ClawSurfaceHigh,
                                disabledContentColor = ClawTextMuted
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_floating_panel_button")
                        ) {
                            Text(
                                text = if (overlayRunning) "CLOSE" else "LAUNCH",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            // My Saved Layouts Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = ClawRedBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.section_saved_layouts).uppercase(),
                            style = MaterialTheme.typography.titleLarge,
                            color = ClawWhite
                        )
                    }
                    Text(
                        text = "${layouts.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ClawTextSecondary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(ClawSurfaceHigh)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            if (layouts.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ClawSurface),
                        border = BorderStroke(1.dp, ClawBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(ClawRedContainer)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.GpsFixed,
                                    contentDescription = null,
                                    tint = ClawRedBright,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Text(
                                text = "No Saved Layouts Yet",
                                style = MaterialTheme.typography.titleLarge,
                                color = ClawWhite
                            )
                            Text(
                                text = "Create your custom BGMI button & joystick layout in landscape mode to start recording click accuracy.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClawTextSecondary
                            )
                            Button(
                                onClick = onCreateLayout,
                                colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .height(48.dp)
                                    .testTag("empty_create_layout_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("CREATE FIRST LAYOUT", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            } else {
                items(layouts, key = { it.id }) { layout ->
                    val isSelected = selectedLayout?.id == layout.id
                    SavedLayoutCard(
                        layout = layout,
                        isSelected = isSelected,
                        sessionCount = sessions.count { it.layoutId == layout.id },
                        onSelect = { onSelectActiveLayout(layout) },
                        onRecord = { onStartPractice(layout.id) },
                        onMasterControl = { onMasterControl(layout.id) },
                        onSmartAdjustCreator = { onSmartAdjustCreator(layout.id) },
                        onEdit = { onEditLayout(layout.id) },
                        onDelete = { layoutToDelete = layout }
                    )
                }
            }

            // Recent Analysis Sessions Preview
            if (sessions.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "RECENT ANALYSIS",
                            style = MaterialTheme.typography.titleLarge,
                            color = ClawWhite
                        )
                        TextButton(
                            onClick = onViewAnalysis,
                            modifier = Modifier.testTag("home_see_all_sessions_button")
                        ) {
                            Text(
                                text = "ALL (${sessions.size})",
                                style = MaterialTheme.typography.labelLarge,
                                color = ClawRedBright
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = ClawRedBright,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                items(sessions.take(3), key = { it.id }) { session ->
                    RecentSessionRow(
                        session = session,
                        onClick = { onOpenSession(session.id) }
                    )
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    layoutToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { layoutToDelete = null },
            containerColor = ClawSurfaceHigh,
            titleContentColor = ClawWhite,
            textContentColor = ClawTextSecondary,
            title = { Text("Delete Layout?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "\"${target.name}\" will be removed from your saved layouts. Existing analysis sessions retain their locked layout snapshot.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteLayout(target.id)
                        layoutToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                    modifier = Modifier.testTag("confirm_delete_layout_button")
                ) {
                    Text("DELETE", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { layoutToDelete = null }) {
                    Text("CANCEL", color = ClawTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SavedLayoutCard(
    layout: LayoutModel,
    isSelected: Boolean,
    sessionCount: Int,
    onSelect: () -> Unit,
    onRecord: () -> Unit,
    onMasterControl: () -> Unit,
    onSmartAdjustCreator: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ClawSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 1.dp,
            color = if (isSelected) ClawRed else ClawBorder
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("saved_layout_card_${layout.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LayoutMiniPreview(
                    controls = layout.controls,
                    aspectRatio = layout.aspectRatio,
                    modifier = Modifier.width(126.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (isSelected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                            contentDescription = if (isSelected) "Active layout" else "Select layout",
                            tint = if (isSelected) ClawRedBright else ClawTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = layout.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = ClawWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${layout.buttonCount} buttons • ${layout.joystickCount} joystick",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClawTextSecondary
                    )
                    Text(
                        text = "${layout.screenWidthPx}×${layout.screenHeightPx} • $sessionCount sessions",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClawTextMuted
                    )
                }
            }

            // Master Control Drill Row + Primary Record/Edit/Delete Actions
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onMasterControl,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ClawRed,
                            contentColor = ClawWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("master_control_button_${layout.id}")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("MASTER CONTROL", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onRecord,
                        border = BorderStroke(1.dp, ClawRed.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ClawRedContainer.copy(alpha = 0.55f),
                            contentColor = ClawWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("record_layout_button_${layout.id}")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ClawRedBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PRACTICE", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }

                OutlinedButton(
                    onClick = onSmartAdjustCreator,
                    border = BorderStroke(1.dp, ClawRedBright.copy(alpha = 0.72f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = ClawRedContainer.copy(alpha = 0.32f),
                        contentColor = ClawWhite
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("smart_adjust_creator_button_${layout.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = ClawRedBright,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "SMART ADJUST CONTROL CREATOR",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        border = BorderStroke(1.dp, ClawBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = ClawSurfaceHigh,
                            contentColor = ClawWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("edit_layout_button_${layout.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit ${layout.name}", modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("EDIT LAYOUT", style = MaterialTheme.typography.labelLarge)
                    }

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClawSurfaceHigh)
                            .testTag("delete_layout_button_${layout.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete ${layout.name}",
                            tint = ClawTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentSessionRow(
    session: AnalysisSessionModel,
    onClick: () -> Unit
) {
    val dateLabel = remember(session.createdAt) {
        SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(Date(session.createdAt))
    }
    Surface(
        color = ClawSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, ClawBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("recent_session_${session.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.sessionName,
                    style = MaterialTheme.typography.titleMedium,
                    color = ClawWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${session.layoutName} • ${session.totalClicks} taps • $dateLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClawTextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${"%.1f".format(session.accuracyPercent)}%",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (session.accuracyPercent >= 75f) TelemetryInside else ClawRedBright
                )
                Text(
                    text = "ON TARGET",
                    style = MaterialTheme.typography.labelSmall,
                    color = ClawTextMuted
                )
            }
        }
    }
}
