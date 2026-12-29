package com.example.data.analysis

import com.example.data.model.AnalysisSessionModel
import com.example.data.model.ClickClassification
import com.example.data.model.ControlElement
import com.example.data.model.LayoutModel
import com.example.data.model.RecordedClick
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class ButtonAdjustmentDiff(
    val controlId: String,
    val label: String,
    val clickCount: Int,
    val moved: Boolean,
    val resized: Boolean,
    val deltaXPct: Float,
    val deltaYPct: Float,
    val oldSizePct: Float,
    val newSizePct: Float,
    val oldInsidePct: Float,
    val note: String
) {
    val changed: Boolean get() = moved || resized
}

data class SmartAdjustResult(
    val newLayout: LayoutModel,
    val diffs: List<ButtonAdjustmentDiff>,
    val totalClicksUsed: Int,
    val previousSessionsUsed: Int,
    val includedCurrentDrill: Boolean
)

/**
 * Computes a new control layout by adjusting button positions and sizes from
 * real tap coordinates recorded during Master Control drills.
 * Never mutates the original layout; always produces a fresh LayoutModel copy.
 */
object SmartAdjustEngine {

    private const val MIN_SIZE_FRACTION = 0.075f
    private const val MAX_SIZE_FRACTION = 0.28f
    private const val MAX_SHIFT_FRACTION = 0.09f
    private const val SCREEN_MARGIN = 0.01f
    private const val MIN_MOVE_DIFF = 0.005f
    private const val MIN_SIZE_DIFF = 0.004f
    private const val MAX_PREVIOUS_SESSIONS = 3

    fun filterPreviousMasterSessions(
        allSessions: List<AnalysisSessionModel>,
        layoutId: String
    ): List<AnalysisSessionModel> {
        return allSessions
            .filter {
                it.layoutId == layoutId &&
                    it.clicks.isNotEmpty() &&
                    it.sessionName.contains("Master Drill", ignoreCase = true)
            }
            .sortedByDescending { it.createdAt }
            .take(MAX_PREVIOUS_SESSIONS)
    }

    fun buildSmartLayout(
        baseLayout: LayoutModel,
        previousMasterSessions: List<AnalysisSessionModel>,
        currentClicks: List<RecordedClick>,
        screenWidthPx: Int = baseLayout.screenWidthPx,
        screenHeightPx: Int = baseLayout.screenHeightPx,
        suggestedName: String = "${baseLayout.name} Smart"
    ): SmartAdjustResult {
        val w = if (screenWidthPx > 0) screenWidthPx else baseLayout.screenWidthPx
        val h = if (screenHeightPx > 0) screenHeightPx else baseLayout.screenHeightPx
        val aspect = AnalysisEngine.safeAspectRatio(w, h)

        val prevSessions = previousMasterSessions
            .filter { it.layoutId == baseLayout.id && it.clicks.isNotEmpty() }
            .sortedByDescending { it.createdAt }
            .take(MAX_PREVIOUS_SESSIONS)

        val combinedClicks = buildList {
            prevSessions.forEach { addAll(it.clicks) }
            addAll(currentClicks)
        }

        val classified = AnalysisEngine.classifyClicks(baseLayout.controls, combinedClicks, aspect)
        val byControlId = classified
            .filter { it.assignedControlId != null }
            .groupBy { it.assignedControlId!! }

        val diffs = mutableListOf<ButtonAdjustmentDiff>()
        val updatedControls = baseLayout.controls.map { control ->
            if (control.type.isJoystick) {
                return@map control
            }

            val attributed = byControlId[control.id].orEmpty()
            if (attributed.isEmpty()) {
                diffs += ButtonAdjustmentDiff(
                    controlId = control.id,
                    label = control.label,
                    clickCount = 0,
                    moved = false,
                    resized = false,
                    deltaXPct = 0f,
                    deltaYPct = 0f,
                    oldSizePct = control.sizeFraction * 100f,
                    newSizePct = control.sizeFraction * 100f,
                    oldInsidePct = 0f,
                    note = "No taps recorded — kept original"
                )
                return@map control
            }

            val insideCount = attributed.count { it.classification == ClickClassification.INSIDE }
            val insidePct = (insideCount.toFloat() / attributed.size) * 100f

            // Confidence blend prevents wild jumps when only 1–2 taps were recorded
            val posBlend = when {
                attributed.size >= 4 -> 0.80f
                attributed.size >= 2 -> 0.60f
                else -> 0.35f
            }

            val meanX = attributed.map { it.click.x }.average().toFloat()
            val meanY = attributed.map { it.click.y }.average().toFloat()
            val rawDx = (meanX - control.centerX) * posBlend
            val rawDy = (meanY - control.centerY) * posBlend
            val clampedDx = rawDx.coerceIn(-MAX_SHIFT_FRACTION, MAX_SHIFT_FRACTION)
            val clampedDy = rawDy.coerceIn(-MAX_SHIFT_FRACTION, MAX_SHIFT_FRACTION)

            val candidateX = control.centerX + clampedDx
            val candidateY = control.centerY + clampedDy

            // Measure 85th-percentile signed distance around the shifted center
            val shiftedProbe = control.copy(centerX = candidateX, centerY = candidateY)
            val signedDistances = attributed
                .map { AnalysisEngine.signedDistanceToControl(it.click.x, it.click.y, shiftedProbe, aspect) }
                .sorted()
            val p85Idx = ((signedDistances.size - 1) * 0.85f).roundToInt().coerceIn(0, signedDistances.lastIndex)
            val p85Signed = signedDistances[p85Idx]

            val oldSize = control.sizeFraction
            val targetSize = when {
                insidePct < 88f || p85Signed > 0f -> {
                    val growBy = max(p85Signed * 1.45f, if (insidePct < 70f) 0.016f else 0.008f)
                    min(oldSize + growBy, oldSize * 1.38f)
                        .coerceIn(MIN_SIZE_FRACTION, MAX_SIZE_FRACTION)
                }
                attributed.size >= 4 && insidePct >= 95f && p85Signed < -oldSize * 0.14f -> {
                    (oldSize * 0.92f).coerceIn(MIN_SIZE_FRACTION, MAX_SIZE_FRACTION)
                }
                else -> oldSize
            }

            val resized = abs(targetSize - oldSize) >= MIN_SIZE_DIFF
            val finalSize = if (resized) targetSize else oldSize

            // Keep the button fully inside the normalized screen bounds
            val halfH = finalSize / 2f
            val halfW = (finalSize * control.aspectRatio) / (2f * aspect)
            val finalX = candidateX.coerceIn(
                (halfW + SCREEN_MARGIN).coerceAtMost(0.5f),
                (1f - halfW - SCREEN_MARGIN).coerceAtLeast(0.5f)
            )
            val finalY = candidateY.coerceIn(
                (halfH + SCREEN_MARGIN).coerceAtMost(0.5f),
                (1f - halfH - SCREEN_MARGIN).coerceAtLeast(0.5f)
            )

            val actualDx = finalX - control.centerX
            val actualDy = finalY - control.centerY
            val moved = abs(actualDx) >= MIN_MOVE_DIFF || abs(actualDy) >= MIN_MOVE_DIFF
            val appliedX = if (moved) finalX else control.centerX
            val appliedY = if (moved) finalY else control.centerY

            val note = buildNote(moved, resized, actualDx * 100f, actualDy * 100f, oldSize * 100f, finalSize * 100f)
            diffs += ButtonAdjustmentDiff(
                controlId = control.id,
                label = control.label,
                clickCount = attributed.size,
                moved = moved,
                resized = resized,
                deltaXPct = if (moved) actualDx * 100f else 0f,
                deltaYPct = if (moved) actualDy * 100f else 0f,
                oldSizePct = oldSize * 100f,
                newSizePct = finalSize * 100f,
                oldInsidePct = insidePct,
                note = note
            )

            control.copy(
                centerX = appliedX,
                centerY = appliedY,
                sizeFraction = finalSize
            )
        }

        val newLayout = baseLayout.copy(
            id = UUID.randomUUID().toString(),
            name = suggestedName.trim().ifEmpty { "${baseLayout.name} Smart" },
            screenWidthPx = w,
            screenHeightPx = h,
            controls = updatedControls,
            updatedAt = System.currentTimeMillis()
        )

        return SmartAdjustResult(
            newLayout = newLayout,
            diffs = diffs,
            totalClicksUsed = combinedClicks.size,
            previousSessionsUsed = prevSessions.size,
            includedCurrentDrill = currentClicks.isNotEmpty()
        )
    }

    private fun buildNote(
        moved: Boolean,
        resized: Boolean,
        dxPct: Float,
        dyPct: Float,
        oldSizePct: Float,
        newSizePct: Float
    ): String {
        if (!moved && !resized) return "On target — no change needed"
        val parts = mutableListOf<String>()
        if (moved) {
            val moveParts = mutableListOf<String>()
            if (abs(dxPct) >= 0.5f) {
                moveParts += (if (dxPct > 0f) "R " else "L ") + "${fmt1(abs(dxPct))}%"
            }
            if (abs(dyPct) >= 0.5f) {
                moveParts += (if (dyPct > 0f) "D " else "U ") + "${fmt1(abs(dyPct))}%"
            }
            if (moveParts.isNotEmpty()) parts += "Move ${moveParts.joinToString(" ")}"
        }
        if (resized) {
            val verb = if (newSizePct > oldSizePct) "Size ↑" else "Size ↓"
            parts += "$verb ${fmt1(oldSizePct)}%→${fmt1(newSizePct)}%"
        }
        return parts.joinToString(" • ")
    }

    private fun fmt1(value: Float): String {
        val rounded = (value * 10f).roundToInt() / 10f
        return "$rounded"
    }
}
