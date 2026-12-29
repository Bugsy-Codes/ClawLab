package com.example.data.model

import com.squareup.moshi.JsonClass

enum class ControlCategory(val displayName: String) {
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    UTILITY("Utility"),
    VEHICLES("World & Custom")
}

enum class ControlShape {
    CIRCLE,
    ROUNDED_RECT
}

enum class ControlType(
    val displayName: String,
    val shortLabel: String,
    val category: ControlCategory,
    val defaultShape: ControlShape = ControlShape.CIRCLE,
    val defaultSizeFraction: Float = 0.125f,
    val defaultAspectRatio: Float = 1.0f,
    val isJoystick: Boolean = false
) {
    FIRE("Fire Button", "FIRE", ControlCategory.COMBAT, ControlShape.CIRCLE, 0.16f, 1f),
    SCOPE("Scope Button", "SCOPE", ControlCategory.COMBAT, ControlShape.CIRCLE, 0.125f, 1f),
    AIM("Aim Button", "AIM", ControlCategory.COMBAT, ControlShape.CIRCLE, 0.12f, 1f),
    RELOAD("Reload Button", "RELOAD", ControlCategory.COMBAT, ControlShape.CIRCLE, 0.11f, 1f),
    PEEK_LEFT("Peek Left", "PEEK L", ControlCategory.COMBAT, ControlShape.CIRCLE, 0.11f, 1f),
    PEEK_RIGHT("Peek Right", "PEEK R", ControlCategory.COMBAT, ControlShape.CIRCLE, 0.11f, 1f),
    WEAPON_SLOT_1("Weapon Slot 1", "WP 1", ControlCategory.COMBAT, ControlShape.ROUNDED_RECT, 0.105f, 2.0f),
    WEAPON_SLOT_2("Weapon Slot 2", "WP 2", ControlCategory.COMBAT, ControlShape.ROUNDED_RECT, 0.105f, 2.0f),
    WEAPON_SWITCH("Weapon Switch", "SWAP", ControlCategory.COMBAT, ControlShape.CIRCLE, 0.10f, 1f),

    LEFT_JOYSTICK("Left Joystick", "MOVE", ControlCategory.MOVEMENT, ControlShape.CIRCLE, 0.25f, 1f, isJoystick = true),
    RIGHT_JOYSTICK("Right Joystick", "LOOK", ControlCategory.MOVEMENT, ControlShape.CIRCLE, 0.22f, 1f, isJoystick = true),
    JUMP("Jump Button", "JUMP", ControlCategory.MOVEMENT, ControlShape.CIRCLE, 0.12f, 1f),
    CROUCH("Crouch Button", "CROUCH", ControlCategory.MOVEMENT, ControlShape.CIRCLE, 0.115f, 1f),
    PRONE("Prone Button", "PRONE", ControlCategory.MOVEMENT, ControlShape.CIRCLE, 0.115f, 1f),
    FREE_LOOK("Free Look", "EYE", ControlCategory.MOVEMENT, ControlShape.CIRCLE, 0.10f, 1f),

    GRENADE("Grenade Button", "NADE", ControlCategory.UTILITY, ControlShape.CIRCLE, 0.105f, 1f),
    BACKPACK("Backpack Button", "BAG", ControlCategory.UTILITY, ControlShape.CIRCLE, 0.105f, 1f),
    HEAL("Heal Button", "HEAL", ControlCategory.UTILITY, ControlShape.CIRCLE, 0.105f, 1f),
    MAP("Map Button", "MAP", ControlCategory.UTILITY, ControlShape.ROUNDED_RECT, 0.18f, 1.15f),

    VEHICLE("Vehicle Controls", "DRIVE", ControlCategory.VEHICLES, ControlShape.ROUNDED_RECT, 0.11f, 1.45f),
    INTERACTION("Interaction Button", "USE", ControlCategory.VEHICLES, ControlShape.ROUNDED_RECT, 0.105f, 1.45f),
    CUSTOM("Custom Button", "CUSTOM", ControlCategory.VEHICLES, ControlShape.CIRCLE, 0.115f, 1f)
}

@JsonClass(generateAdapter = true)
data class ControlElement(
    val id: String,
    val type: ControlType,
    val label: String = type.shortLabel,
    val centerX: Float, // 0f..1f of layout width
    val centerY: Float, // 0f..1f of layout height
    val sizeFraction: Float = type.defaultSizeFraction, // fraction of min(width, height)
    val alpha: Float = 0.85f,
    val shape: ControlShape = type.defaultShape,
    val aspectRatio: Float = type.defaultAspectRatio
)

@JsonClass(generateAdapter = true)
data class RecordedClick(
    val x: Float, // 0f..1f normalized
    val y: Float, // 0f..1f normalized
    val timestampMs: Long
)

@JsonClass(generateAdapter = true)
data class ButtonAnalysisResult(
    val controlId: String,
    val controlType: ControlType,
    val label: String,
    val originalCenterX: Float,
    val originalCenterY: Float,
    val totalClicks: Int,
    val insideClicks: Int,
    val outsideClicks: Int,
    val nearBoundaryClicks: Int,
    val actualCenterX: Float?,
    val actualCenterY: Float?,
    val insidePercentage: Float,
    val outsidePercentage: Float,
    val deltaXPercent: Float,
    val deltaYPercent: Float,
    val distancePercent: Float,
    val suggestion: String,
    val suggestedDirection: String
)

enum class ClickClassification {
    INSIDE,
    NEAR_BOUNDARY,
    OUTSIDE
}

data class ClassifiedClick(
    val click: RecordedClick,
    val assignedControlId: String?,
    val classification: ClickClassification
)

@JsonClass(generateAdapter = true)
data class LayoutSnapshot(
    val layoutId: String,
    val layoutName: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val orientation: String,
    val controls: List<ControlElement>,
    val backgroundImagePath: String? = null,
    val bgFillBounds: Boolean = true
)

data class LayoutModel(
    val id: String,
    val name: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val orientation: String,
    val controls: List<ControlElement>,
    val createdAt: Long,
    val updatedAt: Long,
    val backgroundImagePath: String? = null,
    val bgFillBounds: Boolean = true
) {
    val joystickCount: Int get() = controls.count { it.type.isJoystick }
    val buttonCount: Int get() = controls.count { !it.type.isJoystick }
    val aspectRatio: Float
        get() = if (screenWidthPx > 0 && screenHeightPx > 0) {
            (screenWidthPx.toFloat() / screenHeightPx.toFloat()).coerceIn(1.3f, 2.5f)
        } else {
            16f / 9f
        }
}

data class AnalysisSessionModel(
    val id: String,
    val layoutId: String,
    val layoutName: String,
    val sessionName: String,
    val createdAt: Long,
    val durationMs: Long,
    val totalClicks: Int,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val layoutSnapshot: LayoutSnapshot,
    val clicks: List<RecordedClick>,
    val buttonStats: List<ButtonAnalysisResult>
) {
    val insideClicksTotal: Int get() = buttonStats.sumOf { it.insideClicks }
    val outsideClicksTotal: Int get() = (totalClicks - insideClicksTotal).coerceAtLeast(0)
    val accuracyPercent: Float
        get() = if (totalClicks > 0) (insideClicksTotal.toFloat() / totalClicks) * 100f else 0f
    val averageOffsetPercent: Float
        get() {
            val active = buttonStats.filter { it.totalClicks > 0 }
            return if (active.isNotEmpty()) active.map { it.distancePercent }.average().toFloat() else 0f
        }
}
