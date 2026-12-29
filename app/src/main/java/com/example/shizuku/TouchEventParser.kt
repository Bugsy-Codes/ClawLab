package com.example.shizuku

/**
 * Pure Kotlin parser for Linux multi-touch Protocol B output from `getevent -l`
 * and device capability output from `getevent -pl`.
 *
 * Strictly counts independent finger-down events (when ABS_MT_TRACKING_ID becomes active)
 * and ignores continuous finger movement (ABS_MT_POSITION_X/Y updates while already down).
 */
data class TouchDeviceInfo(
    val devicePath: String,
    val minX: Int,
    val maxX: Int,
    val minY: Int,
    val maxY: Int
) {
    val rangeX: Float get() = (maxX - minX).coerceAtLeast(1).toFloat()
    val rangeY: Float get() = (maxY - minY).coerceAtLeast(1).toFloat()
}

data class ParsedRawTap(
    val normalizedX: Float, // Native panel X in 0f..1f
    val normalizedY: Float  // Native panel Y in 0f..1f
)

class TouchEventParser(
    private val minX: Int,
    private val maxX: Int,
    private val minY: Int,
    private val maxY: Int
) {
    private data class SlotState(
        var trackingId: Long = -1L,
        var x: Int? = null,
        var y: Int? = null,
        var pendingDown: Boolean = false
    )

    private var currentSlot: Int = 0
    private val slots = mutableMapOf<Int, SlotState>()

    private fun slot(index: Int): SlotState = slots.getOrPut(index) { SlotState() }

    /**
     * Feeds one line from `getevent -l /dev/input/eventX`.
     * Returns newly started finger-down taps when a `SYN_REPORT` packet closes.
     */
    fun feedLine(rawLine: String): List<ParsedRawTap> {
        val line = rawLine.trim()
        if (line.isEmpty()) return emptyList()

        val parts = line.split(WHITESPACE_REGEX)
        // Expected formats:
        // EV_ABS  ABS_MT_POSITION_X  000002cb
        // [  123.45] EV_ABS ABS_MT_POSITION_X 000002cb
        val tokenOffset = if (parts.isNotEmpty() && parts[0].startsWith("[")) {
            parts.indexOfFirst { it.startsWith("EV_") }.takeIf { it >= 0 } ?: return emptyList()
        } else 0

        if (parts.size < tokenOffset + 3) return emptyList()
        val type = parts[tokenOffset]
        val code = parts[tokenOffset + 1]
        val valueToken = parts[tokenOffset + 2]

        when (type) {
            "EV_ABS" -> {
                val rawHex = valueToken.toLongOrNull(16) ?: return emptyList()
                when (code) {
                    "ABS_MT_SLOT" -> {
                        currentSlot = rawHex.toInt().coerceIn(0, 31)
                    }
                    "ABS_MT_TRACKING_ID" -> {
                        val s = slot(currentSlot)
                        // Linux kernel emits 0xffffffff (-1 signed 32-bit) on finger lift
                        if (rawHex == 0xffffffffL || rawHex < 0L) {
                            s.trackingId = -1L
                            s.pendingDown = false
                            s.x = null
                            s.y = null
                        } else {
                            if (s.trackingId != rawHex) {
                                s.trackingId = rawHex
                                s.pendingDown = true
                            }
                        }
                    }
                    "ABS_MT_POSITION_X" -> {
                        slot(currentSlot).x = rawHex.toInt()
                    }
                    "ABS_MT_POSITION_Y" -> {
                        slot(currentSlot).y = rawHex.toInt()
                    }
                }
            }
            "EV_SYN" -> {
                if (code == "SYN_REPORT") {
                    val emitted = mutableListOf<ParsedRawTap>()
                    val rangeX = (maxX - minX).coerceAtLeast(1).toFloat()
                    val rangeY = (maxY - minY).coerceAtLeast(1).toFloat()
                    for (s in slots.values) {
                        if (s.pendingDown && s.x != null && s.y != null) {
                            val nx = ((s.x!! - minX) / rangeX).coerceIn(0f, 1f)
                            val ny = ((s.y!! - minY) / rangeY).coerceIn(0f, 1f)
                            emitted += ParsedRawTap(nx, ny)
                            // Clear pendingDown so holding/moving this finger never fires again
                            s.pendingDown = false
                        }
                    }
                    return emitted
                }
            }
        }
        return emptyList()
    }

    fun reset() {
        currentSlot = 0
        slots.clear()
    }

    companion object {
        private val WHITESPACE_REGEX = Regex("\\s+")
        private val ADD_DEVICE_REGEX = Regex("add device \\d+:\\s*(/dev/input/event\\d+)")
        private val MIN_REGEX = Regex("min\\s+(-?\\d+)")
        private val MAX_REGEX = Regex("max\\s+(-?\\d+)")

        /**
         * Parses `getevent -pl` output to auto-detect the primary touchscreen input node
         * and its raw X/Y coordinate ranges.
         */
        fun parseTouchDevice(geteventPlOutput: String): TouchDeviceInfo? {
            var currentPath: String? = null
            var minX: Int? = null
            var maxX: Int? = null
            var minY: Int? = null
            var maxY: Int? = null

            fun commitIfValid(): TouchDeviceInfo? {
                val p = currentPath
                if (p != null && minX != null && maxX != null && minY != null && maxY != null && maxX!! > minX!! && maxY!! > minY!!) {
                    return TouchDeviceInfo(p, minX!!, maxX!!, minY!!, maxY!!)
                }
                return null
            }

            for (rawLine in geteventPlOutput.lineSequence()) {
                val line = rawLine.trim()
                val devMatch = ADD_DEVICE_REGEX.find(line)
                if (devMatch != null) {
                    commitIfValid()?.let { return it }
                    currentPath = devMatch.groupValues[1]
                    minX = null; maxX = null; minY = null; maxY = null
                    continue
                }
                if (line.contains("ABS_MT_POSITION_X")) {
                    minX = MIN_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()
                    maxX = MAX_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()
                } else if (line.contains("ABS_MT_POSITION_Y")) {
                    minY = MIN_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()
                    maxY = MAX_REGEX.find(line)?.groupValues?.get(1)?.toIntOrNull()
                }
            }
            return commitIfValid()
        }

        /**
         * Maps native portrait panel normalized coordinates (0..1, 0..1) into the
         * active display rotation coordinates (0 = ROTATION_0, 1 = ROTATION_90,
         * 2 = ROTATION_180, 3 = ROTATION_270).
         */
        fun mapNativeToDisplay(
            nativeX: Float,
            nativeY: Float,
            displayRotation: Int,
            panelIsPortrait: Boolean = true
        ): Pair<Float, Float> {
            if (!panelIsPortrait) {
                return when (displayRotation) {
                    2 -> (1f - nativeX) to (1f - nativeY)
                    else -> nativeX to nativeY
                }
            }
            return when (displayRotation) {
                0 -> nativeX to nativeY
                1 -> nativeY to (1f - nativeX)      // Landscape CCW (standard left-notch)
                2 -> (1f - nativeX) to (1f - nativeY)
                3 -> (1f - nativeY) to nativeX      // Landscape CW (right-notch)
                else -> nativeX to nativeY
            }
        }
    }
}
