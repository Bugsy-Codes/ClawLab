package com.example

import com.example.data.analysis.SmartAdjustEngine
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.ControlElement
import com.example.data.model.ControlType
import com.example.data.model.LayoutModel
import com.example.data.model.LayoutSnapshot
import com.example.data.model.RecordedClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartAdjustEngineTest {

    private fun sampleLayout(): LayoutModel {
        return LayoutModel(
            id = "layout_1",
            name = "4-Finger Claw",
            screenWidthPx = 2400,
            screenHeightPx = 1080,
            orientation = "LANDSCAPE",
            controls = listOf(
                ControlElement(
                    id = "fire",
                    type = ControlType.FIRE,
                    label = "FIRE",
                    centerX = 0.20f,
                    centerY = 0.30f,
                    sizeFraction = 0.14f
                ),
                ControlElement(
                    id = "joy",
                    type = ControlType.LEFT_JOYSTICK,
                    label = "MOVE",
                    centerX = 0.15f,
                    centerY = 0.72f,
                    sizeFraction = 0.25f
                )
            ),
            createdAt = 1L,
            updatedAt = 1L
        )
    }

    @Test
    fun buildSmartLayout_shiftsAndResizesFromClicks_createsNewId_keepsJoystick() {
        val base = sampleLayout()
        val prevSession = AnalysisSessionModel(
            id = "sess_1",
            layoutId = base.id,
            layoutName = base.name,
            sessionName = "${base.name} Master Drill",
            createdAt = 100L,
            durationMs = 15000L,
            totalClicks = 5,
            screenWidthPx = base.screenWidthPx,
            screenHeightPx = base.screenHeightPx,
            layoutSnapshot = LayoutSnapshot(
                layoutId = base.id,
                layoutName = base.name,
                screenWidthPx = base.screenWidthPx,
                screenHeightPx = base.screenHeightPx,
                orientation = "LANDSCAPE",
                controls = base.controls
            ),
            clicks = listOf(
                RecordedClick(0.24f, 0.27f, 1L),
                RecordedClick(0.25f, 0.26f, 2L),
                RecordedClick(0.23f, 0.28f, 3L),
                RecordedClick(0.28f, 0.22f, 4L),
                RecordedClick(0.24f, 0.33f, 5L)
            ),
            buttonStats = emptyList()
        )

        val result = SmartAdjustEngine.buildSmartLayout(
            baseLayout = base,
            previousMasterSessions = listOf(prevSession),
            currentClicks = listOf(RecordedClick(0.245f, 0.275f, 6L))
        )

        assertNotEquals(base.id, result.newLayout.id)
        assertEquals("4-Finger Claw Smart", result.newLayout.name)
        assertEquals(6, result.totalClicksUsed)
        assertEquals(1, result.previousSessionsUsed)
        assertTrue(result.includedCurrentDrill)

        val newFire = result.newLayout.controls.first { it.id == "fire" }
        val newJoy = result.newLayout.controls.first { it.id == "joy" }

        assertTrue("Fire button should shift right toward clicks", newFire.centerX > 0.20f)
        assertTrue("Fire button should shift up toward clicks", newFire.centerY < 0.30f)
        assertTrue("Fire button should grow when taps spread outside", newFire.sizeFraction > 0.14f)
        assertEquals(0.15f, newJoy.centerX, 0.0001f)
        assertEquals(0.25f, newJoy.sizeFraction, 0.0001f)
    }

    @Test
    fun filterPreviousMasterSessions_ignoresOtherLayoutsAndNonMasterSessions() {
        val base = sampleLayout()
        fun makeSession(id: String, layoutId: String, name: String) = AnalysisSessionModel(
            id = id,
            layoutId = layoutId,
            layoutName = base.name,
            sessionName = name,
            createdAt = 10L,
            durationMs = 5000L,
            totalClicks = 1,
            screenWidthPx = 2400,
            screenHeightPx = 1080,
            layoutSnapshot = LayoutSnapshot(layoutId, base.name, 2400, 1080, "LANDSCAPE", base.controls),
            clicks = listOf(RecordedClick(0.2f, 0.3f, 1L)),
            buttonStats = emptyList()
        )

        val filtered = SmartAdjustEngine.filterPreviousMasterSessions(
            allSessions = listOf(
                makeSession("s1", "layout_1", "4-Finger Claw Master Drill"),
                makeSession("s2", "layout_1", "Normal Practice"),
                makeSession("s3", "layout_2", "Other Master Drill")
            ),
            layoutId = "layout_1"
        )

        assertEquals(listOf("s1"), filtered.map { it.id })
    }
}
