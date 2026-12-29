package com.example.ui.screens.master

import android.os.SystemClock
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.UnfoldMore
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.analysis.AnalysisEngine
import com.example.data.analysis.SmartAdjustEngine
import com.example.data.analysis.SmartAdjustResult
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.ControlElement
import com.example.data.model.ControlShape
import com.example.data.model.LayoutModel
import com.example.data.model.RecordedClick
import com.example.data.preferences.AppSettings
import com.example.ui.components.BattlefieldBackdrop
import com.example.ui.components.LockLandscapeImmersive
import com.example.ui.components.icon
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawBorderStrong
import com.example.ui.theme.ClawObsidian
import com.example.ui.theme.ClawRed
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawSurface
import com.example.ui.theme.ClawSurfaceHigh
import com.example.ui.theme.ClawTextMuted
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import com.example.ui.theme.TelemetryInside
import com.example.ui.theme.TelemetryNear
import com.example.ui.theme.TelemetryOutside
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

private enum class DrillPhase {
    COUNTDOWN,
    RUNNING,
    PAUSED,
    SUMMARY
}

private data class ActiveTarget(
    val instanceId: Long,
    val control: ControlElement,
    val spawnedAtMs: Long,
    val activeDurationMs: Long
)

private enum class FeedbackKind { HIT, MISS, TIMEOUT }

private data class TapFeedback(
    val id: Long,
    val x: Float,
    val y: Float,
    val kind: FeedbackKind,
    val createdAtMs: Long,
    val label: String? = null
)

private const val SLOW_START_SPAWNS = 10
private const val SLOW_START_SPAWN_MULT = 1.8f
private const val SLOW_START_ACTIVE_MULT = 1.6f
private const val FEEDBACK_TTL_MS = 520L

@Composable
fun MasterControlScreen(
    layout: LayoutModel,
    settings: AppSettings,
    smartAdjustMode: Boolean = false,
    previousMasterSessions: List<AnalysisSessionModel> = emptyList(),
    onSaveAsAnalysis: (clicks: List<RecordedClick>, durationMs: Long, widthPx: Int, heightPx: Int) -> Unit,
    onCreateSmartLayout: (newLayout: LayoutModel, currentClicks: List<RecordedClick>, durationMs: Long, widthPx: Int, heightPx: Int) -> Unit = { _, _, _, _, _ -> },
    onAutoCreateSmartLayout: (newLayout: LayoutModel, currentClicks: List<RecordedClick>, durationMs: Long, widthPx: Int, heightPx: Int, onSaved: (LayoutModel) -> Unit) -> Unit = { _, _, _, _, _, _ -> },
    onOpenLayoutInEditor: (String) -> Unit = {},
    onBack: () -> Unit
) {
    LockLandscapeImmersive()
    val view = LocalView.current
    val density = LocalDensity.current

    val targetPool = remember(layout.controls) {
        val nonJoy = layout.controls.filterNot { it.type.isJoystick }
        if (nonJoy.isNotEmpty()) nonJoy else layout.controls
    }

    var phase by remember { mutableStateOf(DrillPhase.COUNTDOWN) }
    var countdownText by remember { mutableStateOf("3") }
    var drillRunToken by remember { mutableIntStateOf(0) }
    var spawnCount by remember { mutableIntStateOf(0) }
    var nextTargetId by remember { mutableLongStateOf(1L) }
    var nextFeedbackId by remember { mutableLongStateOf(1L) }
    var lastSpawnedControlId by remember { mutableStateOf<String?>(null) }

    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var nextSpawnAtMs by remember { mutableLongStateOf(0L) }
    var drillActiveAccumMs by remember { mutableLongStateOf(0L) }
    var lastTickMs by remember { mutableLongStateOf(0L) }

    var hits by remember { mutableIntStateOf(0) }
    var misses by remember { mutableIntStateOf(0) }
    var timeouts by remember { mutableIntStateOf(0) }
    var streak by remember { mutableIntStateOf(0) }
    var bestStreak by remember { mutableIntStateOf(0) }
    val reactionTimes = remember { mutableStateListOf<Long>() }
    val recordedClicks = remember { mutableStateListOf<RecordedClick>() }
    val activeTargets = remember { mutableStateListOf<ActiveTarget>() }
    val feedbacks = remember { mutableStateListOf<TapFeedback>() }

    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var hudOffsetX by remember { mutableFloatStateOf(0f) }
    var hudOffsetY by remember { mutableFloatStateOf(0f) }
    var hudSize by remember { mutableStateOf(IntSize.Zero) }
    var hudMinimized by remember { mutableStateOf(false) }
    var smartAdjustPreview by remember { mutableStateOf<SmartAdjustResult?>(null) }
    var autoCreateAttempted by remember { mutableStateOf(false) }
    var autoCreatedResult by remember { mutableStateOf<SmartAdjustResult?>(null) }
    var autoCreatedLayout by remember { mutableStateOf<LayoutModel?>(null) }

    fun currentWarmupProgress(): Float {
        if (!settings.masterSlowStartEnabled) return 1f
        return (spawnCount.toFloat() / SLOW_START_SPAWNS.toFloat()).coerceIn(0f, 1f)
    }

    fun currentSpawnMultiplier(): Float {
        val t = currentWarmupProgress()
        return SLOW_START_SPAWN_MULT + (1f - SLOW_START_SPAWN_MULT) * t
    }

    fun currentActiveMultiplier(): Float {
        val t = currentWarmupProgress()
        return SLOW_START_ACTIVE_MULT + (1f - SLOW_START_ACTIVE_MULT) * t
    }

    fun restartDrill() {
        activeTargets.clear()
        feedbacks.clear()
        recordedClicks.clear()
        reactionTimes.clear()
        hits = 0
        misses = 0
        timeouts = 0
        streak = 0
        bestStreak = 0
        spawnCount = 0
        lastSpawnedControlId = null
        drillActiveAccumMs = 0L
        autoCreateAttempted = false
        autoCreatedResult = null
        autoCreatedLayout = null
        countdownText = "3"
        phase = DrillPhase.COUNTDOWN
        drillRunToken += 1
    }

    // Automatically adjust buttons and create a new layout once when Smart Adjust drill finishes
    LaunchedEffect(phase, smartAdjustMode, drillRunToken) {
        if (phase == DrillPhase.SUMMARY && smartAdjustMode && !autoCreateAttempted) {
            autoCreateAttempted = true
            val result = SmartAdjustEngine.buildSmartLayout(
                baseLayout = layout,
                previousMasterSessions = previousMasterSessions,
                currentClicks = recordedClicks.toList(),
                screenWidthPx = canvasSize.width,
                screenHeightPx = canvasSize.height
            )
            autoCreatedResult = result
            if (result.totalClicksUsed > 0) {
                onAutoCreateSmartLayout(
                    result.newLayout,
                    recordedClicks.toList(),
                    drillActiveAccumMs,
                    canvasSize.width,
                    canvasSize.height
                ) { saved ->
                    autoCreatedLayout = saved
                }
            }
        }
    }

    BackHandler {
        if (phase == DrillPhase.RUNNING) {
            phase = DrillPhase.PAUSED
        } else {
            onBack()
        }
    }

    // 3-second countdown before buttons activate
    LaunchedEffect(drillRunToken) {
        if (phase != DrillPhase.COUNTDOWN) return@LaunchedEffect
        val steps = listOf("3", "2", "1")
        for (step in steps) {
            countdownText = step
            if (settings.hapticsEnabled) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            }
            delay(850L)
        }
        countdownText = "GO!"
        if (settings.hapticsEnabled) {
            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        }
        delay(450L)
        val start = SystemClock.elapsedRealtime()
        nowMs = start
        lastTickMs = start
        nextSpawnAtMs = start + 120L
        phase = DrillPhase.RUNNING
    }

    // Main reflex loop: spawns targets at configured speed (with optional Slow Start ramp)
    // and expires untouched active targets as timeouts.
    LaunchedEffect(phase, targetPool, settings.masterSpawnSpeedMs, settings.masterActiveTimeMs, settings.masterSlowStartEnabled) {
        if (phase != DrillPhase.RUNNING || targetPool.isEmpty()) return@LaunchedEffect
        lastTickMs = SystemClock.elapsedRealtime()
        while (phase == DrillPhase.RUNNING) {
            val now = SystemClock.elapsedRealtime()
            val dt = (now - lastTickMs).coerceIn(0L, 120L)
            lastTickMs = now
            nowMs = now
            drillActiveAccumMs += dt

            // Expire feedback ripples
            feedbacks.removeAll { now - it.createdAtMs >= FEEDBACK_TTL_MS }

            // Expire timed-out active targets
            val expired = activeTargets.filter { now - it.spawnedAtMs >= it.activeDurationMs }
            if (expired.isNotEmpty()) {
                for (item in expired) {
                    activeTargets.remove(item)
                    timeouts += 1
                    streak = 0
                    feedbacks.add(
                        TapFeedback(
                            id = nextFeedbackId++,
                            x = item.control.centerX,
                            y = item.control.centerY,
                            kind = FeedbackKind.TIMEOUT,
                            createdAtMs = now,
                            label = "MISS"
                        )
                    )
                }
            }

            // Spawn next target
            if (now >= nextSpawnAtMs) {
                val candidates = if (targetPool.size > 1) {
                    targetPool.filter { it.id != lastSpawnedControlId }
                } else targetPool
                val picked = candidates[Random.nextInt(candidates.size)]
                lastSpawnedControlId = picked.id
                val activeMs = (settings.masterActiveTimeMs * currentActiveMultiplier()).roundToInt().coerceAtLeast(100).toLong()
                val spawnMs = (settings.masterSpawnSpeedMs * currentSpawnMultiplier()).roundToInt().coerceAtLeast(100).toLong()
                activeTargets.add(
                    ActiveTarget(
                        instanceId = nextTargetId++,
                        control = picked,
                        spawnedAtMs = now,
                        activeDurationMs = activeMs
                    )
                )
                spawnCount += 1
                nextSpawnAtMs = now + spawnMs
            }

            delay(16L)
        }
    }

    val aspect = AnalysisEngine.safeAspectRatio(canvasSize.width, canvasSize.height)
    val avgReactionMs = if (reactionTimes.isNotEmpty()) reactionTimes.average().roundToInt() else 0
    val totalAttempts = hits + misses + timeouts
    val accuracyPct = if (totalAttempts > 0) ((hits.toFloat() / totalAttempts) * 100f).roundToInt() else 0

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        val parentW = with(density) { maxWidth.toPx() }
        val parentH = with(density) { maxHeight.toPx() }

        // Background + optional custom BGMI screenshot
        BattlefieldBackdrop(
            dimOpacity = settings.bgDimOpacity.coerceAtLeast(0.45f),
            customImagePath = layout.backgroundImagePath,
            fillBounds = layout.bgFillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // Full-screen touch canvas: records real ACTION_DOWN taps and checks active targets
        Box(
            modifier = Modifier
                .fillMaxSize()
                .onSizeChanged { canvasSize = it }
                .testTag("master_drill_canvas")
                .pointerInput(phase, targetPool, canvasSize) {
                    awaitPointerEventScope {
                        while (true) {
                            val event = awaitPointerEvent()
                            if (phase != DrillPhase.RUNNING) continue
                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                            val localAspect = AnalysisEngine.safeAspectRatio(canvasSize.width, canvasSize.height)

                            for (change in event.changes) {
                                if (change.changedToDownIgnoreConsumed()) {
                                    val nx = (change.position.x / w).coerceIn(0f, 1f)
                                    val ny = (change.position.y / h).coerceIn(0f, 1f)
                                    val tapNow = SystemClock.elapsedRealtime()
                                    recordedClicks.add(RecordedClick(nx, ny, tapNow))

                                    // Find best hit among currently active targets
                                    val hitTarget = activeTargets
                                        .map { target ->
                                            target to AnalysisEngine.signedDistanceToControl(nx, ny, target.control, localAspect)
                                        }
                                        .filter { (_, dist) -> dist <= 0f }
                                        .minByOrNull { (_, dist) -> dist }
                                        ?.first

                                    if (hitTarget != null) {
                                        val reaction = (tapNow - hitTarget.spawnedAtMs).coerceAtLeast(0L)
                                        activeTargets.remove(hitTarget)
                                        hits += 1
                                        streak += 1
                                        if (streak > bestStreak) bestStreak = streak
                                        reactionTimes.add(reaction)
                                        if (settings.hapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                        }
                                        feedbacks.add(
                                            TapFeedback(
                                                id = nextFeedbackId++,
                                                x = nx,
                                                y = ny,
                                                kind = FeedbackKind.HIT,
                                                createdAtMs = tapNow,
                                                label = "${reaction}ms"
                                            )
                                        )
                                    } else {
                                        misses += 1
                                        streak = 0
                                        if (settings.hapticsEnabled) {
                                            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        }
                                        feedbacks.add(
                                            TapFeedback(
                                                id = nextFeedbackId++,
                                                x = nx,
                                                y = ny,
                                                kind = FeedbackKind.MISS,
                                                createdAtMs = tapNow,
                                                label = "MISS"
                                            )
                                        )
                                    }
                                    change.consume()
                                }
                            }
                        }
                    }
                }
        ) {
            // Draw ghost layout buttons + glowing active target countdown rings + tap ripples
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val activeById = activeTargets.associateBy { it.control.id }

                for (control in layout.controls) {
                    val cx = control.centerX * w
                    val cy = control.centerY * h
                    val base = control.sizeFraction * h
                    val active = activeById[control.id]

                    if (active == null) {
                        val ghostColor = if (control.type.isJoystick) {
                            Color.White.copy(alpha = 0.20f)
                        } else {
                            Color.White.copy(alpha = 0.30f)
                        }
                        if (control.shape == ControlShape.CIRCLE) {
                            val r = base / 2f
                            drawCircle(Color.White.copy(alpha = 0.04f), radius = r, center = Offset(cx, cy))
                            drawCircle(ghostColor, radius = r, center = Offset(cx, cy), style = Stroke(width = 1.6.dp.toPx()))
                        } else {
                            val rw = base * control.aspectRatio
                            val rh = base
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.04f),
                                topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                                size = Size(rw, rh),
                                cornerRadius = CornerRadius(8.dp.toPx())
                            )
                            drawRoundRect(
                                color = ghostColor,
                                topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                                size = Size(rw, rh),
                                cornerRadius = CornerRadius(8.dp.toPx()),
                                style = Stroke(width = 1.6.dp.toPx())
                            )
                        }
                    } else {
                        val remaining = (1f - (nowMs - active.spawnedAtMs).toFloat() / active.activeDurationMs.coerceAtLeast(1L).toFloat())
                            .coerceIn(0f, 1f)
                        val accent = when {
                            remaining > 0.45f -> ClawRedBright
                            remaining > 0.22f -> TelemetryNear
                            else -> TelemetryOutside
                        }

                        if (control.shape == ControlShape.CIRCLE) {
                            val r = base / 2f
                            drawCircle(accent.copy(alpha = 0.28f), radius = r, center = Offset(cx, cy))
                            drawCircle(accent.copy(alpha = 0.42f), radius = r + 6.dp.toPx(), center = Offset(cx, cy), style = Stroke(width = 2.dp.toPx()))
                            drawCircle(ClawWhite.copy(alpha = 0.9f), radius = r, center = Offset(cx, cy), style = Stroke(width = 2.5.dp.toPx()))
                            // Shrinking radial countdown ring
                            val arcR = r + 4.dp.toPx()
                            drawArc(
                                color = accent,
                                startAngle = -90f,
                                sweepAngle = 360f * remaining,
                                useCenter = false,
                                topLeft = Offset(cx - arcR, cy - arcR),
                                size = Size(arcR * 2f, arcR * 2f),
                                style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round)
                            )
                        } else {
                            val rw = base * control.aspectRatio
                            val rh = base
                            drawRoundRect(
                                color = accent.copy(alpha = 0.30f),
                                topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                                size = Size(rw, rh),
                                cornerRadius = CornerRadius(10.dp.toPx())
                            )
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(cx - rw / 2f - 4.dp.toPx(), cy - rh / 2f - 4.dp.toPx()),
                                size = Size(rw + 8.dp.toPx(), rh + 8.dp.toPx()),
                                cornerRadius = CornerRadius(12.dp.toPx()),
                                style = Stroke(width = 3.dp.toPx())
                            )
                            // Bottom shrinking timer bar
                            val barPad = 6.dp.toPx()
                            val maxBarW = (rw - barPad * 2f).coerceAtLeast(8f)
                            drawRoundRect(
                                color = accent,
                                topLeft = Offset(cx - maxBarW / 2f, cy + rh / 2f - 7.dp.toPx()),
                                size = Size(maxBarW * remaining, 4.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx())
                            )
                        }
                    }
                }

                // Expanding hit/miss/timeout feedback ripples
                for (fb in feedbacks) {
                    val progress = ((nowMs - fb.createdAtMs).toFloat() / FEEDBACK_TTL_MS).coerceIn(0f, 1f)
                    val alpha = (1f - progress).coerceIn(0f, 1f)
                    val fx = fb.x * w
                    val fy = fb.y * h
                    val color = when (fb.kind) {
                        FeedbackKind.HIT -> TelemetryInside
                        FeedbackKind.MISS -> TelemetryOutside
                        FeedbackKind.TIMEOUT -> TelemetryNear
                    }
                    val radius = (14.dp.toPx() + progress * 34.dp.toPx())
                    drawCircle(
                        color = color.copy(alpha = alpha * 0.85f),
                        radius = radius,
                        center = Offset(fx, fy),
                        style = Stroke(width = 3.dp.toPx())
                    )
                    if (fb.kind == FeedbackKind.MISS) {
                        val half = 8.dp.toPx()
                        drawLine(color.copy(alpha = alpha), Offset(fx - half, fy - half), Offset(fx + half, fy + half), strokeWidth = 2.5.dp.toPx())
                        drawLine(color.copy(alpha = alpha), Offset(fx + half, fy - half), Offset(fx - half, fy + half), strokeWidth = 2.5.dp.toPx())
                    }
                }
            }

            // Crisp icon + label inside active targets & subtle ghost labels
            if (canvasSize.width > 1 && canvasSize.height > 1) {
                val activeIds = activeTargets.map { it.control.id }.toSet()
                for (control in layout.controls) {
                    val isActive = control.id in activeIds
                    val sizePx = control.sizeFraction * canvasSize.height
                    val wPx = if (control.shape == ControlShape.CIRCLE) sizePx else sizePx * control.aspectRatio
                    val xPx = control.centerX * canvasSize.width - wPx / 2f
                    val yPx = control.centerY * canvasSize.height - sizePx / 2f
                    val wDp = with(density) { wPx.toDp() }
                    val hDp = with(density) { sizePx.toDp() }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .offset { IntOffset(xPx.roundToInt(), yPx.roundToInt()) }
                            .size(width = wDp, height = hDp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = control.type.icon(),
                                contentDescription = null,
                                tint = if (isActive) ClawWhite else ClawWhite.copy(alpha = 0.35f),
                                modifier = Modifier.size(if (isActive) (hDp * 0.36f).coerceIn(14.dp, 30.dp) else (hDp * 0.28f).coerceIn(12.dp, 22.dp))
                            )
                            Text(
                                text = control.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = if (isActive) 10.sp else 8.sp,
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                                ),
                                color = if (isActive) ClawWhite else ClawWhite.copy(alpha = 0.38f),
                                maxLines = 1
                            )
                        }
                    }
                }

                // Reaction ms pop labels
                for (fb in feedbacks) {
                    val text = fb.label ?: continue
                    val progress = ((nowMs - fb.createdAtMs).toFloat() / FEEDBACK_TTL_MS).coerceIn(0f, 1f)
                    val color = when (fb.kind) {
                        FeedbackKind.HIT -> TelemetryInside
                        FeedbackKind.MISS -> TelemetryOutside
                        FeedbackKind.TIMEOUT -> TelemetryNear
                    }
                    val xPx = (fb.x * canvasSize.width - with(density) { 28.dp.toPx() }).roundToInt()
                    val yPx = (fb.y * canvasSize.height - with(density) { (26f + progress * 24f).dp.toPx() }).roundToInt()
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                        color = color,
                        modifier = Modifier
                            .offset { IntOffset(xPx, yPx) }
                            .alpha((1f - progress).coerceIn(0f, 1f))
                    )
                }
            }
        }

        // Movable compact HUD bar so top claw buttons remain unobstructed
        val warmupActive = settings.masterSlowStartEnabled && spawnCount < SLOW_START_SPAWNS
        val speedBadgeText = if (warmupActive) {
            "WARMUP ${"%.1f".format(currentSpawnMultiplier())}×"
        } else {
            "${settings.masterSpawnSpeedMs}ms"
        }
        val maxHudX = ((parentW - hudSize.width) / 2f).coerceAtLeast(0f)
        val maxHudY = (parentH - hudSize.height - 16f).coerceAtLeast(0f)
        val drawnHudX = hudOffsetX.coerceIn(-maxHudX, maxHudX)
        val drawnHudY = hudOffsetY.coerceIn(0f, maxHudY)

        if (hudMinimized) {
            Surface(
                onClick = { hudMinimized = false },
                color = ClawObsidian.copy(alpha = 0.88f),
                shape = CircleShape,
                border = BorderStroke(1.25.dp, ClawRedBright.copy(alpha = 0.85f)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .onSizeChanged { hudSize = it }
                    .offset { IntOffset(drawnHudX.roundToInt(), drawnHudY.roundToInt()) }
                    .height(48.dp)
                    .pointerInput(Unit) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            val curMaxX = ((parentW - hudSize.width) / 2f).coerceAtLeast(0f)
                            val curMaxY = (parentH - hudSize.height - 16f).coerceAtLeast(0f)
                            hudOffsetX = (hudOffsetX + drag.x).coerceIn(-curMaxX, curMaxX)
                            hudOffsetY = (hudOffsetY + drag.y).coerceIn(0f, curMaxY)
                        }
                    }
                    .testTag("master_hud_expand_pill")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = "Drag minimized toolbar",
                        tint = ClawTextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "$hits HIT",
                        style = MaterialTheme.typography.labelLarge,
                        color = TelemetryInside,
                        maxLines = 1
                    )
                    if (streak > 0) {
                        Text(
                            text = "×$streak",
                            style = MaterialTheme.typography.labelLarge,
                            color = ClawRedBright,
                            maxLines = 1
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.UnfoldMore,
                        contentDescription = "Expand toolbar",
                        tint = ClawWhite,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Surface(
                color = ClawObsidian.copy(alpha = 0.90f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ClawBorderStrong),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 8.dp)
                    .onSizeChanged { hudSize = it }
                    .offset { IntOffset(drawnHudX.roundToInt(), drawnHudY.roundToInt()) }
                    .testTag("master_hud_bar")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    // Drag handle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 32.dp, height = 48.dp)
                            .pointerInput(Unit) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val curMaxX = ((parentW - hudSize.width) / 2f).coerceAtLeast(0f)
                                    val curMaxY = (parentH - hudSize.height - 16f).coerceAtLeast(0f)
                                    hudOffsetX = (hudOffsetX + drag.x).coerceIn(-curMaxX, curMaxX)
                                    hudOffsetY = (hudOffsetY + drag.y).coerceIn(0f, curMaxY)
                                }
                            }
                            .testTag("master_hud_drag_handle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragIndicator,
                            contentDescription = "Drag toolbar",
                            tint = ClawTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("master_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Exit drill",
                            tint = ClawWhite
                        )
                    }

                    HudStat(label = "HIT", value = "$hits", valueColor = TelemetryInside)
                    HudStat(label = "MISS", value = "$misses", valueColor = TelemetryOutside)
                    HudStat(label = "TIME", value = "$timeouts", valueColor = TelemetryNear)
                    HudStat(label = "AVG", value = if (avgReactionMs > 0) "${avgReactionMs}ms" else "--", valueColor = ClawWhite)
                    HudStat(label = "STREAK", value = "×$streak", valueColor = ClawRedBright)

                    Surface(
                        color = if (warmupActive) TelemetryNear.copy(alpha = 0.2f) else ClawSurfaceHigh,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (warmupActive) TelemetryNear else ClawBorder)
                    ) {
                        Text(
                            text = speedBadgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (warmupActive) TelemetryNear else ClawTextSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            phase = when (phase) {
                                DrillPhase.RUNNING -> DrillPhase.PAUSED
                                DrillPhase.PAUSED -> DrillPhase.RUNNING
                                else -> phase
                            }
                        },
                        enabled = phase == DrillPhase.RUNNING || phase == DrillPhase.PAUSED,
                        modifier = Modifier.testTag("master_pause_button")
                    ) {
                        Icon(
                            imageVector = if (phase == DrillPhase.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (phase == DrillPhase.PAUSED) "Resume drill" else "Pause drill",
                            tint = ClawWhite
                        )
                    }

                    IconButton(
                        onClick = { restartDrill() },
                        modifier = Modifier.testTag("master_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Restart 3 second countdown",
                            tint = ClawWhite
                        )
                    }

                    IconButton(
                        onClick = { phase = DrillPhase.SUMMARY },
                        enabled = phase == DrillPhase.RUNNING || phase == DrillPhase.PAUSED,
                        modifier = Modifier.testTag("master_stop_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Finish drill and show summary",
                            tint = ClawRedBright
                        )
                    }

                    IconButton(
                        onClick = { hudMinimized = true },
                        modifier = Modifier.testTag("master_hud_minimize_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = "Minimize toolbar",
                            tint = ClawTextSecondary
                        )
                    }
                }
            }
        }

        // Empty layout guard
        if (targetPool.isEmpty()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.72f))
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ClawSurface),
                    border = BorderStroke(1.dp, ClawBorderStrong),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("No Controls In Layout", style = MaterialTheme.typography.headlineMedium, color = ClawWhite)
                        Text(
                            "Add buttons in Edit Layout first to train Master Control.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawTextSecondary
                        )
                        Button(
                            onClick = onBack,
                            colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("GO BACK")
                        }
                    }
                }
            }
        } else if (phase == DrillPhase.COUNTDOWN) {
            val scale by animateFloatAsState(
                targetValue = if (countdownText == "GO!") 1.25f else 1f,
                animationSpec = tween(durationMillis = 220),
                label = "countdownScale"
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .testTag("master_countdown_overlay")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (smartAdjustMode) Icons.Default.AutoFixHigh else Icons.Default.Bolt,
                            contentDescription = null,
                            tint = ClawRedBright,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (smartAdjustMode) {
                                "SMART ADJUST • ${layout.name.uppercase()}"
                            } else {
                                layout.name.uppercase()
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = ClawWhite
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = countdownText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 96.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (countdownText == "GO!") TelemetryInside else ClawRedBright,
                        modifier = Modifier.scale(scale)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Spawn ${settings.masterSpawnSpeedMs}ms • Active ${settings.masterActiveTimeMs}ms" +
                            if (settings.masterSlowStartEnabled) " • Slow Start ON" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClawTextSecondary
                    )
                }
            }
        } else if (phase == DrillPhase.PAUSED) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.65f))
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ClawSurface),
                    border = BorderStroke(1.dp, ClawBorderStrong),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.widthIn(max = 360.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Text("PAUSED", style = MaterialTheme.typography.headlineMedium, color = ClawWhite)
                        Text(
                            "Hits: $hits  •  Misses: $misses  •  Timeouts: $timeouts",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawTextSecondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { phase = DrillPhase.RUNNING },
                                colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                modifier = Modifier.height(48.dp).testTag("master_resume_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("RESUME")
                            }
                            OutlinedButton(
                                onClick = { phase = DrillPhase.SUMMARY },
                                border = BorderStroke(1.dp, ClawBorderStrong),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("FINISH", color = ClawWhite)
                            }
                        }
                    }
                }
            }
        } else if (phase == DrillPhase.SUMMARY) {
            val fastestMs = reactionTimes.minOrNull()?.toInt() ?: 0
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.78f))
                    .testTag("master_summary_overlay")
            ) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = ClawSurface),
                    border = BorderStroke(1.dp, ClawRed.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .padding(16.dp)
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Text(
                            text = if (smartAdjustMode) "SMART ADJUST SUMMARY" else "MASTER DRILL SUMMARY",
                            style = MaterialTheme.typography.headlineMedium,
                            color = ClawWhite
                        )
                        Text(
                            text = if (previousMasterSessions.isNotEmpty()) {
                                "${layout.name} • ${previousMasterSessions.size} previous Master drill(s) ready"
                            } else {
                                layout.name
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawTextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SummaryMetric("ACCURACY", "$accuracyPct%", if (accuracyPct >= 75) TelemetryInside else ClawRedBright)
                            SummaryMetric("HITS", "$hits", TelemetryInside)
                            SummaryMetric("MISSES", "$misses", TelemetryOutside)
                            SummaryMetric("TIMEOUTS", "$timeouts", TelemetryNear)
                        }
                        Row(
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SummaryMetric("BEST STREAK", "×$bestStreak", ClawWhite)
                            SummaryMetric("AVG SPEED", if (avgReactionMs > 0) "${avgReactionMs}ms" else "--", ClawWhite)
                            SummaryMetric("FASTEST", if (fastestMs > 0) "${fastestMs}ms" else "--", TelemetryInside)
                            SummaryMetric("TAPS", "${recordedClicks.size}", ClawTextSecondary)
                        }
                        if (smartAdjustMode) {
                            val result = autoCreatedResult
                            val saved = autoCreatedLayout
                            if (result != null && result.totalClicksUsed > 0) {
                                val adjustedList = result.diffs.filter { it.changed }
                                Surface(
                                    color = TelemetryInside.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, TelemetryInside.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("smart_adjust_auto_created_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = TelemetryInside,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (saved != null) {
                                                    "AUTO-CREATED: ${saved.name}"
                                                } else {
                                                    "CREATING NEW LAYOUT..."
                                                },
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = ClawWhite
                                            )
                                        }
                                        val summaryLine = if (adjustedList.isEmpty()) {
                                            "All buttons already on target (${result.totalClicksUsed} taps analyzed)"
                                        } else {
                                            adjustedList.take(3).joinToString("  •  ") { "${it.label}: ${it.note}" } +
                                                if (adjustedList.size > 3) "  •  +${adjustedList.size - 3} more" else ""
                                        }
                                        Text(
                                            text = summaryLine,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ClawTextSecondary,
                                            maxLines = 2
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = "No taps recorded yet — tap active buttons during the drill so Smart Adjust can auto-create a layout.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TelemetryNear,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else if (recordedClicks.isNotEmpty() || previousMasterSessions.isNotEmpty()) {
                            Button(
                                onClick = {
                                    smartAdjustPreview = SmartAdjustEngine.buildSmartLayout(
                                        baseLayout = layout,
                                        previousMasterSessions = previousMasterSessions,
                                        currentClicks = recordedClicks.toList(),
                                        screenWidthPx = canvasSize.width,
                                        screenHeightPx = canvasSize.height
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ClawSurfaceHigh,
                                    contentColor = ClawWhite
                                ),
                                border = BorderStroke(1.dp, ClawRedBright.copy(alpha = 0.7f)),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("master_smart_adjust_create_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoFixHigh,
                                    contentDescription = null,
                                    tint = ClawRedBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "SMART ADJUST — CREATE NEW LAYOUT",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedButton(
                                onClick = { restartDrill() },
                                border = BorderStroke(1.dp, ClawBorderStrong),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("master_retry_button")
                            ) {
                                Icon(Icons.Default.Refresh, contentDescription = null, tint = ClawWhite, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("RETRY (3S)", color = ClawWhite, style = MaterialTheme.typography.labelLarge)
                            }
                            if (smartAdjustMode) {
                                val saved = autoCreatedLayout
                                Button(
                                    onClick = { if (saved != null) onOpenLayoutInEditor(saved.id) },
                                    enabled = saved != null,
                                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.25f)
                                        .height(48.dp)
                                        .testTag("master_open_new_layout_button")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("OPEN NEW LAYOUT", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        onSaveAsAnalysis(
                                            recordedClicks.toList(),
                                            drillActiveAccumMs,
                                            canvasSize.width,
                                            canvasSize.height
                                        )
                                    },
                                    enabled = recordedClicks.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1.15f)
                                        .height(48.dp)
                                        .testTag("master_save_analysis_button")
                                ) {
                                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("SAVE ANALYSIS", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                            OutlinedButton(
                                onClick = onBack,
                                border = BorderStroke(1.dp, ClawBorderStrong),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(0.75f)
                                    .height(48.dp)
                                    .testTag("master_done_button")
                            ) {
                                Text("DONE", color = ClawWhite, style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }

        smartAdjustPreview?.let { result ->
            SmartAdjustDialog(
                result = result,
                onDismiss = { smartAdjustPreview = null },
                onConfirmCreate = { newLayout ->
                    smartAdjustPreview = null
                    onCreateSmartLayout(
                        newLayout,
                        recordedClicks.toList(),
                        drillActiveAccumMs,
                        canvasSize.width,
                        canvasSize.height
                    )
                }
            )
        }
    }
}

@Composable
private fun HudStat(label: String, value: String, valueColor: Color) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = ClawTextMuted,
            maxLines = 1
        )
    }
}

@Composable
private fun SummaryMetric(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = color,
            textAlign = TextAlign.Center
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ClawTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}
