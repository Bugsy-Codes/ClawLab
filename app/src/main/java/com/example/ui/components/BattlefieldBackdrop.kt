package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ControlElement
import com.example.data.model.ControlShape
import com.example.data.model.ControlType
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawSurface

import java.io.File

/**
 * Shared tactical background image loaded via Coil AsyncImage.
 * Uses the user's saved BGMI control screenshot when provided so players can trace
 * button positions accurately, otherwise displays the default battlefield artwork.
 */
@Composable
fun BattlefieldBackdrop(
    dimOpacity: Float,
    customImagePath: String? = null,
    fillBounds: Boolean = true,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_battlefield_bg_1798473397290)
    } else null

    val customFile = customImagePath?.let { File(it) }?.takeIf { it.exists() }
    val model: Any = customFile ?: R.drawable.img_battlefield_bg_1798473397290
    val scale = if (customFile != null) {
        if (fillBounds) ContentScale.FillBounds else ContentScale.Fit
    } else {
        ContentScale.Crop
    }

    Box(modifier = modifier.background(Color.Black)) {
        AsyncImage(
            model = model,
            contentDescription = if (customFile != null) {
                "Custom BGMI control screenshot background"
            } else {
                "Simulated tactical game view background"
            },
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = scale,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimOpacity.coerceIn(0f, 0.85f)))
        )
    }
}

/**
 * Mini read-only landscape blueprint preview of a saved BGMI layout for cards.
 */
@Composable
fun LayoutMiniPreview(
    controls: List<ControlElement>,
    aspectRatio: Float = 16f / 9f,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .aspectRatio(aspectRatio.coerceIn(1.5f, 2.2f))
            .clip(RoundedCornerShape(8.dp))
            .background(ClawSurface)
            .border(1.dp, ClawBorder, RoundedCornerShape(8.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Subtle tactical crosshair grid
            val gridColor = Color.White.copy(alpha = 0.06f)
            drawLine(gridColor, Offset(w / 2f, 0f), Offset(w / 2f, h), strokeWidth = 1f)
            drawLine(gridColor, Offset(0f, h / 2f), Offset(w, h / 2f), strokeWidth = 1f)
            drawLine(gridColor, Offset(w / 4f, 0f), Offset(w / 4f, h), strokeWidth = 0.5f)
            drawLine(gridColor, Offset(w * 0.75f, 0f), Offset(w * 0.75f, h), strokeWidth = 0.5f)

            for (c in controls) {
                val cx = c.centerX * w
                val cy = c.centerY * h
                val base = c.sizeFraction * h
                val strokeColor = when {
                    c.type == ControlType.FIRE -> ClawRedBright
                    c.type.isJoystick -> Color.White.copy(alpha = 0.8f)
                    else -> Color.White.copy(alpha = 0.55f)
                }
                val fillColor = when {
                    c.type == ControlType.FIRE -> ClawRedBright.copy(alpha = 0.28f)
                    c.type.isJoystick -> Color.White.copy(alpha = 0.08f)
                    else -> Color.White.copy(alpha = 0.14f)
                }
                if (c.shape == ControlShape.CIRCLE) {
                    val r = base / 2f
                    drawCircle(fillColor, radius = r, center = Offset(cx, cy))
                    drawCircle(strokeColor, radius = r, center = Offset(cx, cy), style = Stroke(width = if (c.type.isJoystick) 1.5f else 1.2f))
                    if (c.type.isJoystick) {
                        drawCircle(strokeColor.copy(alpha = 0.6f), radius = r * 0.35f, center = Offset(cx, cy))
                    }
                } else {
                    val rw = base * c.aspectRatio
                    val rh = base
                    drawRoundRect(
                        color = fillColor,
                        topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                        size = Size(rw, rh),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = strokeColor,
                        topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
                        size = Size(rw, rh),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(width = 1.2f)
                    )
                }
            }
        }
    }
}
