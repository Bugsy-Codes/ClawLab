package com.example

import com.example.data.analysis.AnalysisEngine
import com.example.data.model.ClickClassification
import com.example.data.model.ControlElement
import com.example.data.model.ControlShape
import com.example.data.model.ControlType
import com.example.data.model.RecordedClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalysisEngineTest {

    private val fireButton = ControlElement(
        id = "fire-1",
        type = ControlType.FIRE,
        label = "FIRE",
        centerX = 0.80f,
        centerY = 0.70f,
        sizeFraction = 0.16f, // radius = 0.08 in height units
        shape = ControlShape.CIRCLE
    )

    @Test
    fun classifyInsideAndActualCenterShiftRightDown() {
        val aspect = AnalysisEngine.safeAspectRatio(1920, 1080)
        val clicks = listOf(
            RecordedClick(0.80f, 0.70f, 1L), // inside
            RecordedClick(0.82f, 0.72f, 2L), // inside
            RecordedClick(0.84f, 0.74f, 3L), // inside/near
            RecordedClick(0.86f, 0.76f, 4L)  // outside/near
        )

        val classified = AnalysisEngine.classifyClicks(listOf(fireButton), clicks, aspect)
        assertEquals(ClickClassification.INSIDE, classified[0].classification)

        val results = AnalysisEngine.analyze(listOf(fireButton), clicks, aspect)
        val fireResult = results.first()

        assertEquals(4, fireResult.totalClicks)
        assertNotNull(fireResult.actualCenterX)
        assertNotNull(fireResult.actualCenterY)
        assertEquals(0.83f, fireResult.actualCenterX!!, 0.001f)
        assertEquals(0.73f, fireResult.actualCenterY!!, 0.001f)
        assertEquals(3.0f, fireResult.deltaXPercent, 0.1f)
        assertEquals(3.0f, fireResult.deltaYPercent, 0.1f)
        assertTrue(fireResult.suggestedDirection.contains("RIGHT"))
        assertTrue(fireResult.suggestedDirection.contains("DOWN"))
    }

    @Test
    fun roundedRectWeaponSlotHitDetection() {
        val slot = ControlElement(
            id = "wp-1",
            type = ControlType.WEAPON_SLOT_1,
            label = "WP 1",
            centerX = 0.50f,
            centerY = 0.85f,
            sizeFraction = 0.10f,
            shape = ControlShape.ROUNDED_RECT,
            aspectRatio = 2.0f
        )
        val aspect = AnalysisEngine.safeAspectRatio(1920, 1080)
        // Inside horizontal wing
        val inside = AnalysisEngine.signedDistanceToControl(0.54f, 0.85f, slot, aspect)
        assertTrue(inside <= 0f)
        // Clearly above top edge
        val outside = AnalysisEngine.signedDistanceToControl(0.50f, 0.75f, slot, aspect)
        assertTrue(outside > 0f)
    }

    @Test
    fun emptyClicksReportsNoData() {
        val aspect = AnalysisEngine.safeAspectRatio(2400, 1080)
        val results = AnalysisEngine.analyze(listOf(fireButton), emptyList(), aspect)
        assertEquals(0, results.first().totalClicks)
        assertEquals("NO DATA", results.first().suggestedDirection)
    }
}
