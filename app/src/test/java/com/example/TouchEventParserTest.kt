package com.example

import com.example.shizuku.TouchEventParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchEventParserTest {

    @Test
    fun parseTouchDeviceDetectsMultiTouchNodeAndBounds() {
        val sampleOutput = """
            add device 1: /dev/input/event0
              name: "gpio-keys"
            add device 2: /dev/input/event3
              name: "fts_ts"
              events:
                ABS (0003):
                  ABS_MT_SLOT           : value 0, min 0, max 9, fuzz 0, flat 0, resolution 0
                  ABS_MT_TOUCH_MAJOR    : value 0, min 0, max 255, fuzz 0, flat 0, resolution 0
                  ABS_MT_POSITION_X     : value 0, min 0, max 1079, fuzz 0, flat 0, resolution 0
                  ABS_MT_POSITION_Y     : value 0, min 0, max 2399, fuzz 0, flat 0, resolution 0
                  ABS_MT_TRACKING_ID    : value 0, min 0, max 65535, fuzz 0, flat 0, resolution 0
        """.trimIndent()

        val info = TouchEventParser.parseTouchDevice(sampleOutput)
        assertNotNull(info)
        assertEquals("/dev/input/event3", info!!.devicePath)
        assertEquals(0, info.minX)
        assertEquals(1079, info.maxX)
        assertEquals(0, info.minY)
        assertEquals(2399, info.maxY)
    }

    @Test
    fun emitsSingleTapOnDownAndIgnoresContinuousMove() {
        val parser = TouchEventParser(0, 1000, 0, 2000)

        // Finger 0 DOWN at (200, 1000)
        assertTrue(parser.feedLine("EV_ABS ABS_MT_SLOT 00000000").isEmpty())
        assertTrue(parser.feedLine("EV_ABS ABS_MT_TRACKING_ID 00000001").isEmpty())
        assertTrue(parser.feedLine("EV_ABS ABS_MT_POSITION_X 000000c8").isEmpty()) // 200
        assertTrue(parser.feedLine("EV_ABS ABS_MT_POSITION_Y 000003e8").isEmpty()) // 1000
        val downTaps = parser.feedLine("EV_SYN SYN_REPORT 00000000")
        assertEquals(1, downTaps.size)
        assertEquals(0.2f, downTaps[0].normalizedX, 0.001f)
        assertEquals(0.5f, downTaps[0].normalizedY, 0.001f)

        // Continuous drag/move while still down -> MUST emit 0 new clicks!
        assertTrue(parser.feedLine("EV_ABS ABS_MT_POSITION_X 0000012c").isEmpty())
        assertTrue(parser.feedLine("EV_ABS ABS_MT_POSITION_Y 0000044c").isEmpty())
        assertTrue(parser.feedLine("EV_SYN SYN_REPORT 00000000").isEmpty())

        // Simultaneous second finger DOWN in slot 1 -> MUST emit 1 independent tap
        assertTrue(parser.feedLine("EV_ABS ABS_MT_SLOT 00000001").isEmpty())
        assertTrue(parser.feedLine("EV_ABS ABS_MT_TRACKING_ID 00000002").isEmpty())
        assertTrue(parser.feedLine("EV_ABS ABS_MT_POSITION_X 00000320").isEmpty()) // 800
        assertTrue(parser.feedLine("EV_ABS ABS_MT_POSITION_Y 000001f4").isEmpty()) // 500
        val secondTap = parser.feedLine("EV_SYN SYN_REPORT 00000000")
        assertEquals(1, secondTap.size)
        assertEquals(0.8f, secondTap[0].normalizedX, 0.001f)
        assertEquals(0.25f, secondTap[0].normalizedY, 0.001f)

        // Lift finger 0 -> emits 0 clicks
        assertTrue(parser.feedLine("EV_ABS ABS_MT_SLOT 00000000").isEmpty())
        assertTrue(parser.feedLine("EV_ABS ABS_MT_TRACKING_ID ffffffff").isEmpty())
        assertTrue(parser.feedLine("EV_SYN SYN_REPORT 00000000").isEmpty())
    }

    @Test
    fun rotationMappingConvertsPortraitPanelToLandscape() {
        val (rx90, ry90) = TouchEventParser.mapNativeToDisplay(0.2f, 0.8f, displayRotation = 1, panelIsPortrait = true)
        assertEquals(0.8f, rx90, 0.001f)
        assertEquals(0.8f, ry90, 0.001f)

        val (rx270, ry270) = TouchEventParser.mapNativeToDisplay(0.2f, 0.8f, displayRotation = 3, panelIsPortrait = true)
        assertEquals(0.2f, rx270, 0.001f)
        assertEquals(0.2f, ry270, 0.001f)
    }
}
