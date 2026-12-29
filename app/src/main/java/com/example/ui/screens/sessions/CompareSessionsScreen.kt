package com.example.ui.screens.sessions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.AnalysisSessionModel
import com.example.ui.components.formatDurationShort
import com.example.ui.components.icon
import com.example.ui.theme.ClawBlack
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawSurface
import com.example.ui.theme.ClawTextMuted
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import com.example.ui.theme.TelemetryInside
import com.example.ui.theme.TelemetryOriginalCenter

@Composable
fun CompareSessionsScreen(
    sessionA: AnalysisSessionModel,
    sessionB: AnalysisSessionModel,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Compare chronologically: older = baseline A, newer = latest B
    val (first, second) = remember(sessionA, sessionB) {
        if (sessionA.createdAt <= sessionB.createdAt) sessionA to sessionB else sessionB to sessionA
    }
    val accuracyDelta = second.accuracyPercent - first.accuracyPercent
    val driftDelta = second.averageOffsetPercent - first.averageOffsetPercent
    val firstMap = remember(first) { first.buttonStats.associateBy { it.controlId } }
    val secondMap = remember(second) { second.buttonStats.associateBy { it.controlId } }
    val allIds = remember(first, second) { (firstMap.keys + secondMap.keys).toList() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClawBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ClawWhite)
                }
                Column {
                    Text("COMPARE SESSIONS", style = MaterialTheme.typography.headlineMedium, color = ClawWhite)
                    Text("Layout: ${first.layoutName}", style = MaterialTheme.typography.labelSmall, color = TelemetryOriginalCenter)
                }
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ClawSurface),
                        border = BorderStroke(1.dp, ClawBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("SESSION A (EARLIER)", style = MaterialTheme.typography.labelSmall, color = ClawTextMuted)
                                    Text(first.sessionName, style = MaterialTheme.typography.titleMedium, color = ClawWhite)
                                    Text("${first.totalClicks} taps • ${formatDurationShort(first.durationMs)}", style = MaterialTheme.typography.labelSmall, color = ClawTextSecondary)
                                }
                                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                                    Text("SESSION B (LATER)", style = MaterialTheme.typography.labelSmall, color = ClawTextMuted)
                                    Text(second.sessionName, style = MaterialTheme.typography.titleMedium, color = ClawWhite)
                                    Text("${second.totalClicks} taps • ${formatDurationShort(second.durationMs)}", style = MaterialTheme.typography.labelSmall, color = ClawTextSecondary)
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                DeltaBox(
                                    label = "HIT RATE",
                                    aVal = "${"%.1f".format(first.accuracyPercent)}%",
                                    bVal = "${"%.1f".format(second.accuracyPercent)}%",
                                    deltaText = "${if (accuracyDelta >= 0f) "+" else ""}${"%.1f".format(accuracyDelta)}%",
                                    improved = accuracyDelta >= 0f
                                )
                                DeltaBox(
                                    label = "AVG OFFSET",
                                    aVal = "${"%.1f".format(first.averageOffsetPercent)}%",
                                    bVal = "${"%.1f".format(second.averageOffsetPercent)}%",
                                    deltaText = "${if (driftDelta >= 0f) "+" else ""}${"%.1f".format(driftDelta)}%",
                                    improved = driftDelta <= 0f
                                )
                            }
                        }
                    }
                }

                item {
                    Text("PER-BUTTON COMPARISON", style = MaterialTheme.typography.titleLarge, color = ClawWhite)
                }

                items(allIds) { id ->
                    val a = firstMap[id]
                    val b = secondMap[id]
                    val label = b?.label ?: a?.label ?: "Button"
                    val type = b?.controlType ?: a?.controlType ?: return@items
                    val hitDelta = (b?.insidePercentage ?: 0f) - (a?.insidePercentage ?: 0f)

                    Surface(
                        color = ClawSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ClawBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(type.icon(), contentDescription = null, tint = ClawWhite, modifier = Modifier.size(18.dp))
                                Column {
                                    Text(label, style = MaterialTheme.typography.titleMedium, color = ClawWhite)
                                    Text(
                                        "A: ${a?.totalClicks ?: 0} taps  •  B: ${b?.totalClicks ?: 0} taps",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ClawTextMuted
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${"%.0f".format(a?.insidePercentage ?: 0f)}% → ${"%.0f".format(b?.insidePercentage ?: 0f)}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ClawWhite
                                )
                                Text(
                                    text = "${if (hitDelta >= 0f) "+" else ""}${"%.1f".format(hitDelta)}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hitDelta >= 0f) TelemetryInside else ClawRedBright
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeltaBox(
    label: String,
    aVal: String,
    bVal: String,
    deltaText: String,
    improved: Boolean
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ClawTextMuted)
        Text("$aVal → $bVal", style = MaterialTheme.typography.titleMedium, color = ClawWhite)
        Text(
            deltaText,
            style = MaterialTheme.typography.labelMedium,
            color = if (improved) TelemetryInside else ClawRedBright
        )
    }
}
