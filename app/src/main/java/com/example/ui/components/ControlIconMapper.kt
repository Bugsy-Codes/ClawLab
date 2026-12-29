package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.Backpack
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FilterTiltShift
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.KeyboardDoubleArrowDown
import androidx.compose.material.icons.filled.KeyboardDoubleArrowUp
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.ControlType

fun ControlType.icon(): ImageVector = when (this) {
    ControlType.FIRE -> Icons.Default.LocalFireDepartment
    ControlType.SCOPE -> Icons.Default.CenterFocusStrong
    ControlType.AIM -> Icons.Default.GpsFixed
    ControlType.JUMP -> Icons.Default.KeyboardDoubleArrowUp
    ControlType.CROUCH -> Icons.AutoMirrored.Filled.DirectionsRun
    ControlType.PRONE -> Icons.Default.KeyboardDoubleArrowDown
    ControlType.RELOAD -> Icons.Default.Refresh
    ControlType.PEEK_LEFT -> Icons.AutoMirrored.Filled.Undo
    ControlType.PEEK_RIGHT -> Icons.AutoMirrored.Filled.Redo
    ControlType.LEFT_JOYSTICK -> Icons.Default.Gamepad
    ControlType.RIGHT_JOYSTICK -> Icons.Default.FilterTiltShift
    ControlType.GRENADE -> Icons.Default.Whatshot
    ControlType.BACKPACK -> Icons.Default.Backpack
    ControlType.HEAL -> Icons.Default.MedicalServices
    ControlType.WEAPON_SLOT_1 -> Icons.Default.MilitaryTech
    ControlType.WEAPON_SLOT_2 -> Icons.Default.MilitaryTech
    ControlType.WEAPON_SWITCH -> Icons.Default.SwapHoriz
    ControlType.FREE_LOOK -> Icons.Default.Visibility
    ControlType.MAP -> Icons.Default.Map
    ControlType.VEHICLE -> Icons.Default.DirectionsCar
    ControlType.INTERACTION -> Icons.Default.TouchApp
    ControlType.CUSTOM -> Icons.Default.AddCircleOutline
}

fun formatDurationShort(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return "%02d:%02d".format(mins, secs)
}
