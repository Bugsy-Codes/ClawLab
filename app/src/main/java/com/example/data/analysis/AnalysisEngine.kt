package com.example.data.analysis

import com.example.data.model.ButtonAnalysisResult
import com.example.data.model.ClassifiedClick
import com.example.data.model.ClickClassification
import com.example.data.model.ControlElement
import com.example.data.model.ControlShape
import com.example.data.model.RecordedClick
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure Kotlin geometric and statistical engine that maps normalized (0..1)
 * coordinates onto the exact button/joystick boundaries stored in a layout snapshot.
 *
 * Uses aspect-corrected Euclidean distance so circular controls stay truly circular
 * across phones, foldables, and tablets of any resolution.
 */
object AnalysisEngine {

    private const val NEAR_MARGIN_MIN = 0.032f
    private const val NEAR_MARGIN_RATIO = 0.48f
    private const val INFLUENCE_MULTIPLIER = 2.4f
    private const val SHIFT_THRESHOLD_PERCENT = 1.2f

    fun safeAspectRatio(screenWidthPx: Int, screenHeightPx: Int): Float {
        if (screenWidthPx <= 0 || screenHeightPx <= 0) return 16f / 9f
        val longSide = max(screenWidthPx, screenHeightPx).toFloat()
        val shortSide = screenWidthPx.coerceAtMost(screenHeightPx).toFloat()
        return (longSide / shortSide).coerceIn(1.33f, 2.5f)
    }

    /**
     * Returns signed distance from a control's boundary in aspect-corrected normalized units
     * (where 1.0 = height of the landscape canvas).
     * Negative or zero means strictly inside the control boundary.
     */
    fun signedDistanceToControl(
        clickX: Float,
        clickY: Float,
        control: ControlElement,
        aspect: Float
    ): Float {
        val dx = (clickX - control.centerX) * aspect
        val dy = clickY - control.centerY
        return when (control.shape) {
            ControlShape.CIRCLE -> {
                val radius = control.sizeFraction / 2f
                hypot(dx, dy) - radius
            }
            ControlShape.ROUNDED_RECT -> {
                val halfW = (control.sizeFraction * control.aspectRatio) / 2f
                val halfH = control.sizeFraction / 2f
                val qx = abs(dx) - halfW
                val qy = abs(dy) - halfH
                val outsideDist = hypot(max(qx, 0f), max(qy, 0f))
                val insideDist = max(qx, qy).coerceAtMost(0f)
                outsideDist + insideDist
            }
        }
    }

    private fun nearMarginFor(control: ControlElement): Float {
        return max(control.sizeFraction * 0.5f * NEAR_MARGIN_RATIO, NEAR_MARGIN_MIN)
    }

    fun classifyClicks(
        controls: List<ControlElement>,
        clicks: List<RecordedClick>,
        aspect: Float
    ): List<ClassifiedClick> {
        if (controls.isEmpty()) {
            return clicks.map { ClassifiedClick(it, null, ClickClassification.OUTSIDE) }
        }
        return clicks.map { click ->
            var bestControl: ControlElement? = null
            var bestSigned = Float.MAX_VALUE
            var bestCenterDist = Float.MAX_VALUE

            for (control in controls) {
                val signed = signedDistanceToControl(click.x, click.y, control, aspect)
                val centerDist = hypot((click.x - control.centerX) * aspect, click.y - control.centerY)
                val isBetter = when {
                    signed <= 0f && bestSigned > 0f -> true
                    signed > 0f && bestSigned <= 0f -> false
                    signed <= 0f && bestSigned <= 0f -> centerDist < bestCenterDist
                    else -> signed < bestSigned
                }
                if (isBetter) {
                    bestSigned = signed
                    bestCenterDist = centerDist
                    bestControl = control
                }
            }

            if (bestControl == null) {
                ClassifiedClick(click, null, ClickClassification.OUTSIDE)
            } else {
                val nearMargin = nearMarginFor(bestControl)
                val maxInfluence = max(bestControl.sizeFraction * 0.5f * INFLUENCE_MULTIPLIER, 0.14f)
                val classification = when {
                    bestSigned <= 0f -> ClickClassification.INSIDE
                    bestSigned <= nearMargin -> ClickClassification.NEAR_BOUNDARY
                    else -> ClickClassification.OUTSIDE
                }
                val assignedId = if (bestSigned <= maxInfluence) bestControl.id else null
                ClassifiedClick(click, assignedId, classification)
            }
        }
    }

    fun analyze(
        controls: List<ControlElement>,
        clicks: List<RecordedClick>,
        aspect: Float
    ): List<ButtonAnalysisResult> {
        val classified = classifyClicks(controls, clicks, aspect)
        val grouped = classified.filter { it.assignedControlId != null }.groupBy { it.assignedControlId!! }

        return controls.map { control ->
            val attributed = grouped[control.id].orEmpty()
            val insideCount = attributed.count { it.classification == ClickClassification.INSIDE }
            val nearCount = attributed.count { it.classification == ClickClassification.NEAR_BOUNDARY }
            val outsideCount = attributed.size - insideCount
            val total = attributed.size

            val actualX = if (total > 0) attributed.map { it.click.x }.average().toFloat() else null
            val actualY = if (total > 0) attributed.map { it.click.y }.average().toFloat() else null

            val insidePct = if (total > 0) (insideCount.toFloat() / total) * 100f else 0f
            val outsidePct = if (total > 0) (outsideCount.toFloat() / total) * 100f else 0f

            val deltaXPct = if (actualX != null) (actualX - control.centerX) * 100f else 0f
            val deltaYPct = if (actualY != null) (actualY - control.centerY) * 100f else 0f
            val distancePct = if (actualX != null && actualY != null) {
                hypot((actualX - control.centerX) * aspect, actualY - control.centerY) * 100f
            } else {
                0f
            }

            val (direction, suggestion) = buildSuggestion(
                control = control,
                total = total,
                deltaXPct = deltaXPct,
                deltaYPct = deltaYPct,
                distancePct = distancePct,
                insidePct = insidePct
            )

            ButtonAnalysisResult(
                controlId = control.id,
                controlType = control.type,
                label = control.label,
                originalCenterX = control.centerX,
                originalCenterY = control.centerY,
                totalClicks = total,
                insideClicks = insideCount,
                outsideClicks = outsideCount,
                nearBoundaryClicks = nearCount,
                actualCenterX = actualX,
                actualCenterY = actualY,
                insidePercentage = insidePct,
                outsidePercentage = outsidePct,
                deltaXPercent = deltaXPct,
                deltaYPercent = deltaYPct,
                distancePercent = distancePct,
                suggestion = suggestion,
                suggestedDirection = direction
            )
        }
    }

    private fun buildSuggestion(
        control: ControlElement,
        total: Int,
        deltaXPct: Float,
        deltaYPct: Float,
        distancePct: Float,
        insidePct: Float
    ): Pair<String, String> {
        if (total == 0) {
            return "NO DATA" to "Record taps around ${control.label} to evaluate placement."
        }
        if (distancePct < SHIFT_THRESHOLD_PERCENT && insidePct >= 85f) {
            return "ON TARGET" to "Your clicks average right on center. Keep ${control.label} here."
        }

        val parts = mutableListOf<String>()
        val dirTags = mutableListOf<String>()
        if (abs(deltaXPct) >= 0.8f) {
            val h = if (deltaXPct > 0f) "right" else "left"
            parts += "$h ${formatOneDecimal(abs(deltaXPct))}%"
            dirTags += h.uppercase()
        }
        if (abs(deltaYPct) >= 0.8f) {
            val v = if (deltaYPct > 0f) "down" else "up"
            parts += "$v ${formatOneDecimal(abs(deltaYPct))}%"
            dirTags += v.uppercase()
        }

        if (parts.isEmpty()) {
            return if (insidePct < 75f) {
                "ENLARGE" to "Clicks are centered but spread outside the edge. Consider slightly enlarging ${control.label} in BGMI."
            } else {
                "ON TARGET" to "Placement is well aligned with your finger landing zone."
            }
        }

        val dirLabel = dirTags.joinToString(" + ")
        val movePhrase = parts.joinToString(" and ")
        val extra = if (insidePct < 65f) " Consider increasing button size slightly too." else ""
        return dirLabel to "Consider shifting ${control.label} $movePhrase in BGMI.$extra"
    }

    private fun formatOneDecimal(value: Float): String {
        val rounded = (value * 10f).roundToInt() / 10f
        return "$rounded"
    }
}
