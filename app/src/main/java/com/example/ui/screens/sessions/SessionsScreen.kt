package com.example.ui.screens.sessions

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CompareArrows
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.LayoutModel
import com.example.ui.components.formatDurationShort
import com.example.ui.theme.ClawBlack
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawBorderStrong
import com.example.ui.theme.ClawRed
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawRedContainer
import com.example.ui.theme.ClawSurface
import com.example.ui.theme.ClawSurfaceHigh
import com.example.ui.theme.ClawTextMuted
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import com.example.ui.theme.TelemetryInside
import com.example.ui.theme.TelemetryOriginalCenter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SessionsScreen(
    sessions: List<AnalysisSessionModel>,
    layouts: List<LayoutModel>,
    onOpenSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onCompareSessions: (String, String) -> Unit,
    onEditLayout: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var filterLayoutId by remember { mutableStateOf<String?>(null) }
    var compareMode by remember { mutableStateOf(false) }
    var compareSelection by remember { mutableStateOf<List<String>>(emptyList()) }
    var deleteTarget by remember { mutableStateOf<AnalysisSessionModel?>(null) }

    val availableLayoutTabs = remember(sessions, layouts) {
        val ids = sessions.map { it.layoutId to it.layoutName }.distinctBy { it.first }
        ids
    }

    val filteredSessions = remember(sessions, filterLayoutId) {
        if (filterLayoutId == null) sessions else sessions.filter { it.layoutId == filterLayoutId }
    }

    val selectedCompareLayoutId = remember(compareSelection, sessions) {
        compareSelection.firstOrNull()?.let { firstId ->
            sessions.find { it.id == firstId }?.layoutId
        }
    }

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
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("sessions_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ClawWhite)
                    }
                    Text(
                        text = "ANALYSIS SESSIONS",
                        style = MaterialTheme.typography.headlineMedium,
                        color = ClawWhite
                    )
                }

                if (sessions.size >= 2) {
                    OutlinedButton(
                        onClick = {
                            compareMode = !compareMode
                            compareSelection = emptyList()
                        },
                        border = BorderStroke(1.dp, if (compareMode) ClawRed else ClawBorderStrong),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (compareMode) ClawRedContainer else ClawSurface,
                            contentColor = if (compareMode) ClawRedBright else ClawWhite
                        ),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(48.dp)
                            .testTag("sessions_compare_mode_button")
                    ) {
                        Icon(Icons.Default.CompareArrows, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (compareMode) "DONE" else "COMPARE", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (compareMode) {
                Surface(
                    color = ClawRedContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, ClawRed.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (compareSelection.size < 2) {
                                "Select 2 sessions from the same layout (${compareSelection.size}/2)"
                            } else {
                                "Ready to compare!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawWhite,
                            modifier = Modifier.weight(1f)
                        )
                        if (compareSelection.size == 2) {
                            Button(
                                onClick = {
                                    onCompareSessions(compareSelection[0], compareSelection[1])
                                    compareMode = false
                                    compareSelection = emptyList()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("sessions_run_compare_button")
                            ) {
                                Text("OPEN COMPARE", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }

            // Layout Filter Chips (never mixes unrelated layouts!)
            if (availableLayoutTabs.size > 1) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = filterLayoutId == null,
                            onClick = { filterLayoutId = null },
                            label = { Text("All (${sessions.size})", style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClawRed,
                                selectedLabelColor = ClawWhite,
                                containerColor = ClawSurfaceHigh,
                                labelColor = ClawTextSecondary
                            )
                        )
                    }
                    items(availableLayoutTabs) { (id, name) ->
                        FilterChip(
                            selected = filterLayoutId == id,
                            onClick = { filterLayoutId = id },
                            label = { Text(name, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClawRed,
                                selectedLabelColor = ClawWhite,
                                containerColor = ClawSurfaceHigh,
                                labelColor = ClawTextSecondary
                            )
                        )
                    }
                }
            }

            if (filteredSessions.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(ClawRedContainer)
                        ) {
                            Icon(Icons.Default.Analytics, contentDescription = null, tint = ClawRedBright, modifier = Modifier.size(30.dp))
                        }
                        Text("No Analysis Sessions Yet", style = MaterialTheme.typography.titleLarge, color = ClawWhite)
                        Text(
                            "Create a layout, tap Practice & Record, capture real clicks, and press Save Analysis to inspect your accuracy here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawTextSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredSessions, key = { it.id }) { session ->
                        val isPicked = compareSelection.contains(session.id)
                        val isDisabledForCompare = compareMode &&
                            selectedCompareLayoutId != null &&
                            session.layoutId != selectedCompareLayoutId &&
                            !isPicked
                        val canEditSource = layouts.any { it.id == session.layoutId }
                        val dateText = remember(session.createdAt) {
                            SimpleDateFormat("MMM d, yyyy • HH:mm", Locale.getDefault()).format(Date(session.createdAt))
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = ClawSurface),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                width = if (isPicked) 1.5.dp else 1.dp,
                                color = if (isPicked) ClawRedBright else ClawBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(enabled = !isDisabledForCompare) {
                                    if (compareMode) {
                                        compareSelection = when {
                                            isPicked -> compareSelection - session.id
                                            compareSelection.size < 2 -> compareSelection + session.id
                                            else -> listOf(compareSelection[1], session.id)
                                        }
                                    } else {
                                        onOpenSession(session.id)
                                    }
                                }
                                .testTag("session_card_${session.id}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (compareMode) {
                                            Icon(
                                                imageVector = if (isPicked) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                                contentDescription = null,
                                                tint = if (isPicked) ClawRedBright else if (isDisabledForCompare) ClawTextMuted.copy(alpha = 0.3f) else ClawTextSecondary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = session.sessionName,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = if (isDisabledForCompare) ClawTextMuted else ClawWhite,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${session.layoutName} • $dateText",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ClawTextSecondary
                                            )
                                        }
                                    }

                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "${"%.1f".format(session.accuracyPercent)}%",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = if (session.accuracyPercent >= 75f) TelemetryInside else ClawRedBright
                                        )
                                        Text("ON TARGET", style = MaterialTheme.typography.labelSmall, color = ClawTextMuted)
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    SessionMetric("TAPS", "${session.totalClicks}")
                                    SessionMetric("DURATION", formatDurationShort(session.durationMs))
                                    SessionMetric("AVG DRIFT", "${"%.1f".format(session.averageOffsetPercent)}%")
                                    SessionMetric("INSIDE", "${session.insideClicksTotal}")
                                }

                                if (!compareMode) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = { onOpenSession(session.id) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("open_analysis_button_${session.id}")
                                        ) {
                                            Icon(Icons.Default.Analytics, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("VIEW ANALYSIS", style = MaterialTheme.typography.labelLarge)
                                        }
                                        if (canEditSource) {
                                            IconButton(
                                                onClick = { onEditLayout(session.layoutId) },
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(ClawSurfaceHigh)
                                            ) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit source layout", tint = TelemetryOriginalCenter, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        IconButton(
                                            onClick = { deleteTarget = session },
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ClawSurfaceHigh)
                                                .testTag("delete_session_button_${session.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "Delete session", tint = ClawTextSecondary, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            containerColor = ClawSurfaceHigh,
            title = { Text("Delete Session?", style = MaterialTheme.typography.titleLarge, color = ClawWhite) },
            text = { Text("Delete \"${target.sessionName}\" and all recorded click data?", color = ClawTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSession(target.id)
                        deleteTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed)
                ) {
                    Text("DELETE", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("CANCEL", color = ClawTextSecondary)
                }
            }
        )
    }
}

@Composable
private fun SessionMetric(label: String, value: String) {
    Column {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = ClawTextMuted)
        Text(text = value, style = MaterialTheme.typography.labelMedium, color = ClawWhite)
    }
}
