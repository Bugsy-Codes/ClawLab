package com.example.ui.screens.master

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.analysis.ButtonAdjustmentDiff
import com.example.data.analysis.SmartAdjustResult
import com.example.data.model.LayoutModel
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawBorderStrong
import com.example.ui.theme.ClawRed
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawSurface
import com.example.ui.theme.ClawSurfaceHigh
import com.example.ui.theme.ClawTextMuted
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import com.example.ui.theme.TelemetryInside

@Composable
fun SmartAdjustDialog(
    result: SmartAdjustResult,
    onDismiss: () -> Unit,
    onConfirmCreate: (LayoutModel) -> Unit
) {
    var layoutName by remember(result.newLayout.id) { mutableStateOf(result.newLayout.name) }
    val adjustedCount = remember(result.diffs) { result.diffs.count { it.changed } }

    val sourceSummary = remember(result) {
        val parts = mutableListOf<String>()
        if (result.previousSessionsUsed > 0) {
            val s = if (result.previousSessionsUsed == 1) "session" else "sessions"
            parts += "${result.previousSessionsUsed} previous Master $s"
        }
        if (result.includedCurrentDrill) {
            parts += "current drill"
        }
        if (parts.isEmpty()) {
            "No Master Control taps found yet"
        } else {
            "Based on ${parts.joinToString(" + ")} • ${result.totalClicksUsed} taps"
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = ClawSurface),
            border = BorderStroke(1.dp, ClawRed.copy(alpha = 0.75f)),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .testTag("smart_adjust_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoFixHigh,
                        contentDescription = null,
                        tint = ClawRedBright,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SMART ADJUST CONTROL CREATOR",
                            style = MaterialTheme.typography.titleLarge,
                            color = ClawWhite
                        )
                        Text(
                            text = sourceSummary,
                            style = MaterialTheme.typography.labelSmall,
                            color = ClawTextSecondary
                        )
                    }
                    Surface(
                        color = if (adjustedCount > 0) TelemetryInside.copy(alpha = 0.16f) else ClawSurfaceHigh,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, if (adjustedCount > 0) TelemetryInside else ClawBorder)
                    ) {
                        Text(
                            text = "$adjustedCount ADJUSTED",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (adjustedCount > 0) TelemetryInside else ClawTextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                if (result.totalClicksUsed == 0) {
                    Text(
                        text = "Run a quick Master Control drill and tap a few active buttons first so Smart Adjust can calculate real finger drift and sizes.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClawTextSecondary
                    )
                } else {
                    OutlinedTextField(
                        value = layoutName,
                        onValueChange = { layoutName = it.take(40) },
                        label = { Text("New Layout Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ClawRed,
                            unfocusedBorderColor = ClawBorderStrong,
                            focusedTextColor = ClawWhite,
                            unfocusedTextColor = ClawWhite,
                            focusedLabelColor = ClawRedBright,
                            unfocusedLabelColor = ClawTextSecondary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("smart_adjust_name_input")
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 170.dp)
                    ) {
                        items(result.diffs, key = { it.controlId }) { diff ->
                            SmartAdjustDiffRow(diff)
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        border = BorderStroke(1.dp, ClawBorderStrong),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("smart_adjust_cancel_button")
                    ) {
                        Text("CANCEL", color = ClawWhite, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            val trimmed = layoutName.trim().ifEmpty { result.newLayout.name }
                            onConfirmCreate(result.newLayout.copy(name = trimmed))
                        },
                        enabled = result.totalClicksUsed > 0,
                        colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.35f)
                            .height(48.dp)
                            .testTag("smart_adjust_confirm_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("CREATE NEW LAYOUT", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartAdjustDiffRow(diff: ButtonAdjustmentDiff) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ClawSurfaceHigh)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = diff.label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ClawWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (diff.clickCount > 0) {
                    Text(
                        text = "${diff.clickCount} taps",
                        style = MaterialTheme.typography.labelSmall,
                        color = ClawTextMuted
                    )
                }
            }
            Text(
                text = diff.note,
                style = MaterialTheme.typography.bodySmall,
                color = if (diff.changed) TelemetryInside else ClawTextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Icon(
            imageVector = if (diff.changed) Icons.Default.AutoFixHigh else Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (diff.changed) ClawRedBright else ClawTextMuted,
            modifier = Modifier.size(16.dp)
        )
    }
}
