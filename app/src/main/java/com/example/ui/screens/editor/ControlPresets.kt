package com.example.ui.screens.editor

import com.example.data.model.ControlElement
import com.example.data.model.ControlType
import java.util.UUID

/**
 * Optional one-tap starting layouts inside the Editor ONLY when a user explicitly taps
 * "Starter Layout" from the control palette (never auto-inserted or fake analysis data).
 */
object ControlPresets {
    fun fourFingerClaw(): List<ControlElement> = listOf(
        el(ControlType.LEFT_JOYSTICK, 0.16f, 0.72f, 0.25f, 0.75f),
        el(ControlType.FIRE, 0.12f, 0.24f, 0.17f, 0.85f),
        el(ControlType.FIRE, 0.80f, 0.68f, 0.14f, 0.78f),
        el(ControlType.SCOPE, 0.88f, 0.24f, 0.135f, 0.85f),
        el(ControlType.PEEK_LEFT, 0.27f, 0.20f, 0.11f, 0.78f),
        el(ControlType.PEEK_RIGHT, 0.36f, 0.20f, 0.11f, 0.78f),
        el(ControlType.JUMP, 0.90f, 0.56f, 0.12f, 0.8f),
        el(ControlType.CROUCH, 0.84f, 0.84f, 0.12f, 0.8f),
        el(ControlType.PRONE, 0.73f, 0.86f, 0.11f, 0.75f),
        el(ControlType.RELOAD, 0.68f, 0.72f, 0.11f, 0.78f),
        el(ControlType.GRENADE, 0.63f, 0.86f, 0.10f, 0.75f),
        el(ControlType.HEAL, 0.36f, 0.86f, 0.10f, 0.75f),
        el(ControlType.BACKPACK, 0.08f, 0.88f, 0.10f, 0.75f),
        el(ControlType.WEAPON_SLOT_1, 0.44f, 0.88f, 0.095f, 0.72f),
        el(ControlType.WEAPON_SLOT_2, 0.56f, 0.88f, 0.095f, 0.72f),
        el(ControlType.FREE_LOOK, 0.76f, 0.32f, 0.095f, 0.72f),
        el(ControlType.MAP, 0.91f, 0.11f, 0.15f, 0.72f)
    )

    fun twoThumbBasic(): List<ControlElement> = listOf(
        el(ControlType.LEFT_JOYSTICK, 0.17f, 0.72f, 0.26f, 0.78f),
        el(ControlType.FIRE, 0.81f, 0.68f, 0.17f, 0.88f),
        el(ControlType.SCOPE, 0.90f, 0.42f, 0.13f, 0.82f),
        el(ControlType.JUMP, 0.92f, 0.62f, 0.12f, 0.8f),
        el(ControlType.CROUCH, 0.86f, 0.85f, 0.12f, 0.8f),
        el(ControlType.PRONE, 0.74f, 0.86f, 0.11f, 0.75f),
        el(ControlType.RELOAD, 0.70f, 0.71f, 0.115f, 0.8f),
        el(ControlType.BACKPACK, 0.08f, 0.88f, 0.105f, 0.75f),
        el(ControlType.HEAL, 0.35f, 0.86f, 0.10f, 0.75f),
        el(ControlType.WEAPON_SLOT_1, 0.45f, 0.88f, 0.095f, 0.72f),
        el(ControlType.WEAPON_SLOT_2, 0.57f, 0.88f, 0.095f, 0.72f),
        el(ControlType.MAP, 0.91f, 0.12f, 0.16f, 0.72f)
    )

    private fun el(
        type: ControlType,
        cx: Float,
        cy: Float,
        size: Float,
        alpha: Float
    ) = ControlElement(
        id = UUID.randomUUID().toString(),
        type = type,
        label = type.shortLabel,
        centerX = cx,
        centerY = cy,
        sizeFraction = size,
        alpha = alpha,
        shape = type.defaultShape,
        aspectRatio = type.defaultAspectRatio
    )
}
