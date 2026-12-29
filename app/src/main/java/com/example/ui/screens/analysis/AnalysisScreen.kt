package com.example.ui.screens.analysis

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.analysis.AnalysisEngine
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.ButtonAnalysisResult
import com.example.data.model.ClickClassification
import com.example.data.model.ControlShape
import com.example.data.model.ControlType
import com.example.data.preferences.AppSettings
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
import com.example.ui.theme.TelemetryActualCenter
import com.example.ui.theme.TelemetryInside
import com.example.ui.theme.TelemetryNear
import com.example.ui.theme.TelemetryOriginalCenter
import com.example.ui.theme.TelemetryOutside
import com.example.ui.theme.TelemetryVectorLine
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Completely LOCKED, read-only landscape analysis overlay.
 *
 * Displays the exact saved layout snapshot associated with the session,
 * all individual recorded click dots, per-button clusters, original vs actual
 * click centers, shift vectors, and manual optimization advice.
 *
 * No button can ever be dragged, resized, or deleted inside this view.
 */
@Composable
fun AnalysisScreen(
    session: AnalysisSessionModel,
    settings: AppSettings,
    canEditSourceLayout: Boolean,
    onEditLayout: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LockLandscapeImmersive()

    var selectedControlId by remember { mutableStateOf<String?>(null) }
    var showDots by remember { mutableStateOf(true) }
    var showCenters by remember { mutableStateOf(true) }
    var barMinimized by remember { mutableStateOf(false) }
    var barOffsetX by remember { mutableFloatStateOf(0f) }
    var barOffsetY by remember { mutableFloatStateOf(0f) }
    var barSize by remember { mutableStateOf(IntSize.Zero) }
    var parentSize by remember { mutableStateOf(IntSize(1, 1)) }

    val snapshot = session.layoutSnapshot
    val aspect = remember(session) {
        AnalysisEngine.safeAspectRatio(session.screenWidthPx, session.screenHeightPx)
    }
    val classifiedClicks = remember(session, aspect) {
        AnalysisEngine.classifyClicks(snapshot.controls, session.clicks, aspect)
    }
    val statsByControlId = remember(session) {
        session.buttonStats.associateBy { it.controlId }
    }
    val selectedStat: ButtonAnalysisResult? = remember(selectedControlId, statsByControlId) {
        selectedControlId?.let { statsByControlId[it] }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClawBlack)
            .onSizeChanged { parentSize = it }
    ) {
        // 1. Tactical Battlefield or Custom Screenshot Backdrop
        BattlefieldBackdrop(
            dimOpacity = (settings.bgDimOpacity + 0.12f).coerceAtMost(0.75f),
            customImagePath = snapshot.backgroundImagePath,
            fillBounds = snapshot.bgFillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // 2. LOCKED Layout Snapshot + Click Dots + Centers & Vectors
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = null,
                    indication = null,
                    onClick = { selectedControlId = null }
                )
        ) {
            val density = LocalDensity.current
            val areaW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val areaH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val shortSide = minOf(areaW, areaH)
            val dotRadiusPx = with(density) { (settings.dotSizeDp / 2f).dp.toPx() }

            // A) Locked Controls Layer (read-only selection ONLY, zero drag/resize!)
            snapshot.controls.forEach { control ->
                val isSelected = selectedControlId == control.id
                val dimmed = selectedControlId != null && !isSelected
                val heightPx = (control.sizeFraction * shortSide).coerceAtLeast(48f)
                val widthPx = if (control.shape == ControlShape.CIRCLE) heightPx else heightPx * control.aspectRatio
                val offsetX = (control.centerX * areaW - widthPx / 2f).roundToInt()
                val offsetY = (control.centerY * areaH - heightPx / 2f).roundToInt()
                val shape = if (control.shape == ControlShape.CIRCLE) CircleShape else RoundedCornerShape(10.dp)
                val stat = statsByControlId[control.id]

                val borderCol = when {
                    isSelected -> TelemetryOriginalCenter
                    dimmed -> Color.White.copy(alpha = 0.22f)
                    control.type == ControlType.FIRE -> ClawRedBright.copy(alpha = 0.78f)
                    else -> Color.White.copy(alpha = 0.65f)
                }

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
                            Color.Black.copy(
                                alpha = if (dimmed) 0.16f else if (isSelected) 0.48f else 0.30f
                            )
                        )
                        .border(
                            width = if (isSelected) 2.5.dp else 1.25.dp,
                            color = borderCol,
                            shape = shape
                        )
                        .clickable {
                            selectedControlId = if (isSelected) null else control.id
                        }
                        .testTag("analysis_locked_control_${control.id}")
                ) {
                    if (control.type.isJoystick) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val r = size.minDimension / 2f
                            val c = Offset(size.width / 2f, size.height / 2f)
                            drawCircle(
                                color = borderCol.copy(alpha = if (dimmed) 0.18f else 0.45f),
                                radius = r * 0.34f,
                                center = c,
                                style = Stroke(2f)
                            )
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = control.type.icon(),
                                contentDescription = control.label,
                                tint = borderCol,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = control.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (dimmed) ClawTextMuted else ClawWhite,
                                maxLines = 1
                            )
                            if (stat != null && stat.totalClicks > 0 && !dimmed) {
                                Text(
                                    text = "${stat.insidePercentage.roundToInt()}%",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 8.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (stat.insidePercentage >= 75f) TelemetryInside else ClawRedBright
                                )
                            }
                        }
                    }
                }
            }

            // B) Click Dots, Cluster Halos, Original Center, Actual Click Center & Shift Vector Canvas
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Draw cluster glow behind individual dots
                if (showDots) {
                    for (entry in classifiedClicks) {
                        val isRelevant = selectedControlId == null || entry.assignedControlId == selectedControlId
                        val alphaScale = if (isRelevant) 1f else 0.12f
                        val px = entry.click.x * w
                        val py = entry.click.y * h
                        val dotColor = when (entry.classification) {
                            ClickClassification.INSIDE -> TelemetryInside
                            ClickClassification.NEAR_BOUNDARY -> TelemetryNear
                            ClickClassification.OUTSIDE -> TelemetryOutside
                        }
                        // Soft cluster heat halo
                        drawCircle(
                            color = dotColor.copy(alpha = 0.16f * alphaScale),
                            radius = dotRadiusPx * 2.4f,
                            center = Offset(px, py)
                        )
                    }

                    // Individual click dots on top (never hidden by center markers!)
                    for (entry in classifiedClicks) {
                        val isRelevant = selectedControlId == null || entry.assignedControlId == selectedControlId
                        val alphaScale = if (isRelevant) 1f else 0.14f
                        val px = entry.click.x * w
                        val py = entry.click.y * h
                        val dotColor = when (entry.classification) {
                            ClickClassification.INSIDE -> TelemetryInside
                            ClickClassification.NEAR_BOUNDARY -> TelemetryNear
                            ClickClassification.OUTSIDE -> TelemetryOutside
                        }
                        drawCircle(
                            color = Color.Black.copy(alpha = 0.55f * alphaScale),
                            radius = dotRadiusPx + 1.2f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = dotColor.copy(alpha = 0.92f * alphaScale),
                            radius = dotRadiusPx,
                            center = Offset(px, py)
                        )
                    }
                }

                // Draw Original Button Centers, Actual Click Centers, and Offset Shift Vector
                if (showCenters) {
                    val targets = if (selectedControlId != null) {
                        session.buttonStats.filter { it.controlId == selectedControlId }
                    } else {
                        session.buttonStats
                    }

                    for (stat in targets) {
                        val ox = stat.originalCenterX * w
                        val oy = stat.originalCenterY * h

                        // Original center crosshair (Cyan)
                        drawLine(TelemetryOriginalCenter, Offset(ox - 10f, oy), Offset(ox + 10f, oy), 2.5f)
                        drawLine(TelemetryOriginalCenter, Offset(ox, oy - 10f), Offset(ox, oy + 10f), 2.5f)
                        drawCircle(TelemetryOriginalCenter, radius = 3.5f, center = Offset(ox, oy))

                        if (stat.actualCenterX != null && stat.actualCenterY != null && stat.totalClicks > 0) {
                            val ax = stat.actualCenterX * w
                            val ay = stat.actualCenterY * h

                            // Vector line from original center -> actual click center
                            drawLine(
                                color = TelemetryVectorLine,
                                start = Offset(ox, oy),
                                end = Offset(ax, ay),
                                strokeWidth = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f))
                            )

                            // Small directional arrowhead at actual center
                            val angle = atan2(ay - oy, ax - ox)
                            val distPx = kotlin.math.hypot(ax - ox, ay - oy)
                            if (distPx > 14f) {
                                val headLen = 11f
                                drawLine(
                                    TelemetryVectorLine,
                                    Offset(ax, ay),
                                    Offset(
                                        ax - headLen * cos(angle - 0.5f),
                                        ay - headLen * sin(angle - 0.5f)
                                    ),
                                    2.5f
                                )
                                drawLine(
                                    TelemetryVectorLine,
                                    Offset(ax, ay),
                                    Offset(
                                        ax - headLen * cos(angle + 0.5f),
                                        ay - headLen * sin(angle + 0.5f)
                                    ),
                                    2.5f
                                )
                            }

                            // Actual click center target ring (Crimson + White core)
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.7f),
                                radius = 11f,
                                center = Offset(ax, ay)
                            )
                            drawCircle(
                                color = TelemetryActualCenter,
                                radius = 9f,
                                center = Offset(ax, ay),
                                style = Stroke(width = 3f)
                            )
                            drawCircle(
                                color = ClawWhite,
                                radius = 3.5f,
                                center = Offset(ax, ay)
                            )
                        }
                    }
                }
            }
        }

        // 3. Floating, Draggable & Minimizable Top Read-Only Header Bar (clearly communicates LOCKED status!)
        val maxBarX = ((parentSize.width - barSize.width) / 2f).coerceAtLeast(0f)
        val maxBarY = (parentSize.height - barSize.height - 16f).coerceAtLeast(0f)
        val drawnBarX = barOffsetX.coerceIn(-maxBarX, maxBarX)
        val drawnBarY = barOffsetY.coerceIn(0f, maxBarY)

        if (barMinimized) {
            Surface(
                onClick = { barMinimized = false },
                color = ClawBlack.copy(alpha = 0.88f),
                shape = CircleShape,
                border = BorderStroke(1.25.dp, ClawRedBright.copy(alpha = 0.85f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp)
                    .onSizeChanged { barSize = it }
                    .offset { IntOffset(drawnBarX.roundToInt(), drawnBarY.roundToInt()) }
                    .height(48.dp)
                    .zIndex(20f)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val curMaxX = ((parentSize.width - barSize.width) / 2f).coerceAtLeast(0f)
                            val curMaxY = (parentSize.height - barSize.height - 16f).coerceAtLeast(0f)
                            barOffsetX = (barOffsetX + drag.x).coerceIn(-curMaxX, curMaxX)
                            barOffsetY = (barOffsetY + drag.y).coerceIn(0f, curMaxY)
                        }
                    }
                    .testTag("analysis_bar_expand_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = "Drag minimized analysis bar",
                        tint = ClawTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = ClawRedBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${"%.0f".format(session.accuracyPercent)}% HIT",
                        style = MaterialTheme.typography.labelLarge,
                        color = ClawWhite,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.UnfoldMore,
                        contentDescription = "Expand analysis bar",
                        tint = ClawWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Surface(
                color = ClawBlack.copy(alpha = 0.88f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClawBorderStrong),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp, start = 12.dp, end = 12.dp)
                    .onSizeChanged { barSize = it }
                    .offset { IntOffset(drawnBarX.roundToInt(), drawnBarY.roundToInt()) }
                    .zIndex(20f)
                    .testTag("analysis_floating_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    // Drag handle so users can move the top bar away from claw buttons
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 32.dp, height = 48.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val curMaxX = ((parentSize.width - barSize.width) / 2f).coerceAtLeast(0f)
                                    val curMaxY = (parentSize.height - barSize.height - 16f).coerceAtLeast(0f)
                                    barOffsetX = (barOffsetX + drag.x).coerceIn(-curMaxX, curMaxX)
                                    barOffsetY = (barOffsetY + drag.y).coerceIn(0f, curMaxY)
                                }
                            }
                            .testTag("analysis_bar_drag_handle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragIndicator,
                            contentDescription = "Drag analysis bar",
                            tint = ClawTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("analysis_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ClawWhite, modifier = Modifier.size(20.dp))
                    }

                    Column(modifier = Modifier.widthIn(max = 175.dp).padding(end = 4.dp)) {
                        Text(
                            text = session.sessionName,
                            style = MaterialTheme.typography.labelLarge,
                            color = ClawWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Lock, contentDescription = null, tint = ClawRedBright, modifier = Modifier.size(11.dp))
                            Text(
                                text = "LOCKED • ${session.totalClicks} TAPS • ${"%.1f".format(session.accuracyPercent)}% HIT",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClawRedBright,
                                maxLines = 1
                            )
                        }
                    }

                    IconButton(
                        onClick = { showDots = !showDots },
                        modifier = Modifier.testTag("analysis_toggle_dots_button")
                    ) {
                        Icon(
                            imageVector = if (showDots) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = "Toggle click dots",
                            tint = if (showDots) TelemetryInside else ClawTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { showCenters = !showCenters },
                        modifier = Modifier.testTag("analysis_toggle_centers_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = "Toggle center vectors",
                            tint = if (showCenters) TelemetryOriginalCenter else ClawTextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    if (canEditSourceLayout) {
                        OutlinedButton(
                            onClick = { onEditLayout(session.layoutId) },
                            border = BorderStroke(1.dp, ClawBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ClawWhite),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("analysis_edit_layout_button")
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("EDIT LAYOUT", style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    IconButton(
                        onClick = { barMinimized = true },
                        modifier = Modifier.testTag("analysis_bar_minimize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Minimize analysis bar",
                            tint = ClawTextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 4. Bottom Legend when no specific button is selected
        if (selectedStat == null) {
            Surface(
                color = ClawBlack.copy(alpha = 0.80f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, ClawBorder),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
                    .zIndex(20f)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    AnalysisLegend(TelemetryInside, "Inside")
                    AnalysisLegend(TelemetryNear, "Near")
                    AnalysisLegend(TelemetryOutside, "Outside")
                    AnalysisLegend(TelemetryOriginalCenter, "Original Ctr")
                    AnalysisLegend(TelemetryActualCenter, "Actual Ctr")
                    Text(
                        text = "• Tap any button to inspect",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClawTextSecondary
                    )
                }
            }
        }

        // 5. Compact Per-Button Telemetry & Optimization Card (when button is selected!)
        selectedStat?.let { stat ->
            val alignEnd = stat.originalCenterX < 0.5f
            Surface(
                color = ClawBlack.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, TelemetryOriginalCenter.copy(alpha = 0.75f)),
                modifier = Modifier
                    .align(if (alignEnd) Alignment.BottomEnd else Alignment.BottomStart)
                    .padding(14.dp)
                    .widthIn(min = 250.dp, max = 315.dp)
                    .zIndex(25f)
                    .testTag("analysis_button_inspector_card")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = stat.controlType.icon(),
                                contentDescription = null,
                                tint = TelemetryOriginalCenter,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stat.label.uppercase(),
                                style = MaterialTheme.typography.titleLarge,
                                color = ClawWhite
                            )
                        }

                        Surface(
                            color = if (stat.suggestedDirection == "ON TARGET") TelemetryInside.copy(alpha = 0.18f)
                            else if (stat.suggestedDirection == "NO DATA") ClawSurfaceHigh
                            else ClawRedContainer,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(
                                1.dp,
                                if (stat.suggestedDirection == "ON TARGET") TelemetryInside
                                else if (stat.suggestedDirection == "NO DATA") ClawBorder
                                else ClawRed
                            )
                        ) {
                            Text(
                                text = stat.suggestedDirection,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (stat.suggestedDirection == "ON TARGET") TelemetryInside
                                else if (stat.suggestedDirection == "NO DATA") ClawTextSecondary
                                else ClawRedBright,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Key counts
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        StatMiniCell("TOTAL", "${stat.totalClicks}", ClawWhite)
                        StatMiniCell("INSIDE", "${stat.insideClicks} (${stat.insidePercentage.roundToInt()}%)", TelemetryInside)
                        StatMiniCell("OUTSIDE", "${stat.outsideClicks} (${stat.outsidePercentage.roundToInt()}%)", TelemetryOutside)
                        StatMiniCell("NEAR", "${stat.nearBoundaryClicks}", TelemetryNear)
                    }

                    // Original vs Actual Centre comparison
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClawSurface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "Button centre:  X ${"%.1f".format(stat.originalCenterX * 100)}%, Y ${"%.1f".format(stat.originalCenterY * 100)}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TelemetryOriginalCenter
                        )
                        if (stat.actualCenterX != null && stat.actualCenterY != null) {
                            Text(
                                text = "Actual centre:  X ${"%.1f".format(stat.actualCenterX * 100)}%, Y ${"%.1f".format(stat.actualCenterY * 100)}%",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryActualCenter
                            )
                            Text(
                                text = "Shift offset:   ${"%.1f".format(stat.distancePercent)}%  (ΔX ${signedFmt(stat.deltaXPercent)}%, ΔY ${signedFmt(stat.deltaYPercent)}%)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TelemetryVectorLine
                            )
                        } else {
                            Text(
                                text = "Actual centre:  No clicks recorded",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClawTextMuted
                            )
                        }
                    }

                    // Manual position optimization suggestion
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stat.suggestion,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawWhite,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { selectedControlId = null },
                            modifier = Modifier.testTag("analysis_close_inspector_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close inspector", tint = ClawTextSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniCell(label: String, value: String, color: Color) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = ClawTextMuted)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun AnalysisLegend(color: Color, label: String) {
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

private fun signedFmt(v: Float): String {
    val prefix = if (v > 0f) "+" else ""
    return "$prefix${"%.1f".format(v)}"
}
