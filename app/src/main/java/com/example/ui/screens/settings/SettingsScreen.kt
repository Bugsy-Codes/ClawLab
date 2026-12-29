package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.preferences.SettingsRepository
import com.example.ui.theme.ClawBorderStrong
import com.example.ui.theme.TelemetryOriginalCenter
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.preferences.AppSettings
import com.example.overlay.FloatingOverlayService
import com.example.shizuku.ShizukuStatus
import com.example.shizuku.ShizukuUiState
import com.example.ui.theme.ClawBlack
import com.example.ui.theme.ClawBorder
import com.example.ui.theme.ClawRed
import com.example.ui.theme.ClawRedBright
import com.example.ui.theme.ClawRedContainer
import com.example.ui.theme.ClawSurface
import com.example.ui.theme.ClawSurfaceHigh
import com.example.ui.theme.ClawTextSecondary
import com.example.ui.theme.ClawWhite
import com.example.ui.theme.TelemetryInside
import com.example.ui.theme.TelemetryNear
import com.example.ui.theme.TelemetryOutside
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    settings: AppSettings,
    shizukuState: ShizukuUiState,
    onRefreshShizuku: () -> Unit,
    onRequestShizukuPermission: () -> Unit,
    onDetectShizukuDevice: () -> Unit,
    onToggleShizukuPanelOrientation: (Boolean) -> Unit,
    onMasterSpawnSpeedChange: (Int) -> Unit,
    onMasterActiveTimeChange: (Int) -> Unit,
    onMasterSlowStartChange: (Boolean) -> Unit,
    onAddCustomSpawnPreset: (Int) -> Unit,
    onRemoveCustomSpawnPreset: (Int) -> Unit,
    onAddCustomActivePreset: (Int) -> Unit,
    onRemoveCustomActivePreset: (Int) -> Unit,
    onDotSizeChange: (Float) -> Unit,
    onShowDotsLiveChange: (Boolean) -> Unit,
    onShowGridChange: (Boolean) -> Unit,
    onShowCrosshairChange: (Boolean) -> Unit,
    onSnapToGridChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onBgDimChange: (Float) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var overlayGranted by remember { mutableStateOf(FloatingOverlayService.canDrawOverlays(context)) }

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
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = ClawWhite)
                }
                Text("SETTINGS", style = MaterialTheme.typography.headlineMedium, color = ClawWhite)
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Master Control Muscle Memory Drill Settings
                item {
                    SettingsCard("MASTER CONTROL") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bolt,
                                contentDescription = null,
                                tint = ClawRedBright,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Configure reflex drill timing for your saved layouts.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClawTextSecondary
                            )
                        }

                        MsPresetPicker(
                            title = "Button Spawn Speed",
                            subtitle = "Time interval between each new active button",
                            selectedMs = settings.masterSpawnSpeedMs,
                            defaultPresets = SettingsRepository.DEFAULT_SPAWN_PRESETS,
                            customPresets = settings.masterCustomSpawnPresets,
                            onSelect = onMasterSpawnSpeedChange,
                            onAddCustom = onAddCustomSpawnPreset,
                            onRemoveCustom = onRemoveCustomSpawnPreset,
                            tagPrefix = "spawn"
                        )

                        Spacer(Modifier.height(4.dp))

                        MsPresetPicker(
                            title = "Button Active Time",
                            subtitle = "How long each button stays tappable before expiring",
                            selectedMs = settings.masterActiveTimeMs,
                            defaultPresets = SettingsRepository.DEFAULT_ACTIVE_PRESETS,
                            customPresets = settings.masterCustomActivePresets,
                            onSelect = onMasterActiveTimeChange,
                            onAddCustom = onAddCustomActivePreset,
                            onRemoveCustom = onRemoveCustomActivePreset,
                            tagPrefix = "active"
                        )

                        Spacer(Modifier.height(4.dp))

                        SettingSwitchRow(
                            title = "Slow Start",
                            subtitle = "Start at 1.8× slower speed and smoothly ramp up to your target ms",
                            checked = settings.masterSlowStartEnabled,
                            onCheckedChange = onMasterSlowStartChange
                        )
                    }
                }

                // Click Dot Visualization
                item {
                    SettingsCard("CLICK VISUALIZATION") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Click Dot Size", style = MaterialTheme.typography.titleMedium, color = ClawWhite)
                                Text("${settings.dotSizeDp.roundToInt()} dp", style = MaterialTheme.typography.labelSmall, color = ClawRedBright)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(settings.dotSizeDp.dp).clip(CircleShape).background(TelemetryInside))
                                Box(Modifier.size(settings.dotSizeDp.dp).clip(CircleShape).background(TelemetryNear))
                                Box(Modifier.size(settings.dotSizeDp.dp).clip(CircleShape).background(TelemetryOutside))
                            }
                        }
                        Slider(
                            value = settings.dotSizeDp,
                            onValueChange = onDotSizeChange,
                            valueRange = 4f..16f,
                            colors = SliderDefaults.colors(
                                thumbColor = ClawRedBright,
                                activeTrackColor = ClawRed,
                                inactiveTrackColor = ClawSurfaceHigh
                            ),
                            modifier = Modifier.testTag("settings_dot_size_slider")
                        )
                        SettingSwitchRow(
                            title = "Show live click dots",
                            subtitle = "Display colored dots immediately while recording taps",
                            checked = settings.showDotsDuringRecording,
                            onCheckedChange = onShowDotsLiveChange
                        )
                        SettingSwitchRow(
                            title = "Haptic tap feedback",
                            subtitle = "Light tactile pulse on every recorded finger tap",
                            checked = settings.hapticsEnabled,
                            onCheckedChange = onHapticsChange
                        )
                    }
                }

                // Editor Preferences
                item {
                    SettingsCard("LAYOUT EDITOR") {
                        SettingSwitchRow(
                            title = "Alignment grid",
                            subtitle = "Show 5% tactical grid lines while dragging buttons",
                            checked = settings.showGridInEditor,
                            onCheckedChange = onShowGridChange
                        )
                        SettingSwitchRow(
                            title = "Center crosshair",
                            subtitle = "Display screen midpoint reference reticle",
                            checked = settings.showCenterCrosshair,
                            onCheckedChange = onShowCrosshairChange
                        )
                        SettingSwitchRow(
                            title = "Snap to grid",
                            subtitle = "Align dragged controls to 2.5% increments",
                            checked = settings.snapToGrid,
                            onCheckedChange = onSnapToGridChange
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Battlefield Dim", style = MaterialTheme.typography.titleMedium, color = ClawWhite)
                            Text("${(settings.bgDimOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = ClawTextSecondary)
                        }
                        Slider(
                            value = settings.bgDimOpacity,
                            onValueChange = onBgDimChange,
                            valueRange = 0f..0.75f,
                            colors = SliderDefaults.colors(
                                thumbColor = ClawRedBright,
                                activeTrackColor = ClawRed,
                                inactiveTrackColor = ClawSurfaceHigh
                            )
                        )
                    }
                }

                // Overlay Permission Status
                item {
                    SettingsCard("FLOATING OVERLAY PERMISSION") {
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
                                Icon(
                                    imageVector = if (overlayGranted) Icons.Default.CheckCircle else Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (overlayGranted) TelemetryInside else TelemetryNear,
                                    modifier = Modifier.size(20.dp)
                                )
                                Column {
                                    Text(
                                        text = if (overlayGranted) "Display Over Apps Granted" else "Permission Required",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = ClawWhite
                                    )
                                    Text(
                                        text = "Allows the compact ClawLab floating icon above games",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ClawTextSecondary
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        val intent = Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:${context.packageName}")
                                        )
                                        context.startActivity(intent)
                                    }
                                    overlayGranted = FloatingOverlayService.canDrawOverlays(context)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Text("OPEN", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Shizuku Live Background Touch Capture (Read-Only getevent)
                item {
                    SettingsCard("SHIZUKU LIVE BGMI TOUCH READER (READ-ONLY)") {
                        val (statusLabel, statusColor) = when (shizukuState.status) {
                            ShizukuStatus.NOT_INSTALLED -> "Shizuku App Not Installed" to TelemetryNear
                            ShizukuStatus.NOT_RUNNING -> "Shizuku Installed — Start via Wireless Debugging" to TelemetryNear
                            ShizukuStatus.PERMISSION_REQUIRED -> "Shizuku Running — Tap Grant Below" to ClawRedBright
                            ShizukuStatus.READY -> "Connected & Ready for Live BGMI Capture" to TelemetryInside
                            ShizukuStatus.LISTENING -> "Actively Reading Touches (Read-Only)" to TelemetryInside
                            ShizukuStatus.ERROR -> "Error: ${shizukuState.lastError ?: "Check Shizuku"}" to ClawRedBright
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (shizukuState.isReadyOrListening) Icons.Default.CheckCircle else Icons.Default.Warning,
                                contentDescription = null,
                                tint = statusColor,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(text = statusLabel, style = MaterialTheme.typography.titleMedium, color = ClawWhite)
                        }

                        Text(
                            text = shizukuState.detectedDevice?.let {
                                "Touchscreen: ${it.devicePath} (${it.maxX}×${it.maxY})"
                            } ?: "Reads passive raw finger taps via shell `getevent -l` while you play BGMI normally. Zero touch injection, zero game file or memory access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawTextSecondary
                        )

                        shizukuState.lastError?.takeIf { shizukuState.status != ShizukuStatus.ERROR }?.let { err ->
                            Text(text = err, style = MaterialTheme.typography.labelSmall, color = ClawRedBright)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    when (shizukuState.status) {
                                        ShizukuStatus.PERMISSION_REQUIRED -> onRequestShizukuPermission()
                                        ShizukuStatus.READY, ShizukuStatus.LISTENING -> onDetectShizukuDevice()
                                        else -> onRefreshShizuku()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_shizuku_action_button")
                            ) {
                                Text(
                                    text = when (shizukuState.status) {
                                        ShizukuStatus.PERMISSION_REQUIRED -> "GRANT SHIZUKU"
                                        ShizukuStatus.READY, ShizukuStatus.LISTENING -> "DETECT SCREEN"
                                        else -> "REFRESH STATUS"
                                    },
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            if (shizukuState.status == ShizukuStatus.NOT_INSTALLED) {
                                Button(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/"))
                                            )
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = ClawSurfaceHigh),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Text("GET APP", style = MaterialTheme.typography.labelLarge, color = ClawWhite)
                                }
                            }
                        }

                        SettingSwitchRow(
                            title = "Portrait-native touch panel",
                            subtitle = "Keep ON for almost all phones so BGMI landscape coordinates align accurately",
                            checked = shizukuState.panelIsPortrait,
                            onCheckedChange = onToggleShizukuPanelOrientation
                        )
                    }
                }

                // Honest Android Security & BGMI Account Safety Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ClawRedContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.dp, ClawRed.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = ClawRedBright, modifier = Modifier.size(20.dp))
                                Text(
                                    text = stringResource(R.string.privacy_notice_title).uppercase(),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ClawWhite
                                )
                            }
                            Text(
                                text = stringResource(R.string.privacy_notice_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClawTextSecondary
                            )
                        }
                    }
                }

                // About & Creator Contact Card
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = ClawSurface),
                        border = BorderStroke(1.dp, ClawBorderStrong),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_about_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = ClawRedBright,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "ABOUT CLAWLAB",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ClawWhite
                                )
                            }

                            Text(
                                text = "ClawLab is built with AI and created by magisk_vivek.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ClawWhite
                            )

                            Text(
                                text = "Contact & Support",
                                style = MaterialTheme.typography.labelLarge,
                                color = ClawTextSecondary
                            )

                            Surface(
                                color = ClawSurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ClawBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        runCatching {
                                            val emailIntent = Intent(
                                                Intent.ACTION_SENDTO,
                                                Uri.parse("mailto:vroy0531@gmail.com")
                                            )
                                            context.startActivity(emailIntent)
                                        }
                                    }
                                    .testTag("settings_contact_email")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Email,
                                            contentDescription = "Email",
                                            tint = ClawRedBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "vroy0531@gmail.com",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ClawWhite
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = "Open email app",
                                        tint = ClawTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Surface(
                                color = ClawSurfaceHigh,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, ClawBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        runCatching {
                                            val igIntent = Intent(
                                                Intent.ACTION_VIEW,
                                                Uri.parse("https://instagram.com/magisk_vivek")
                                            )
                                            context.startActivity(igIntent)
                                        }
                                    }
                                    .testTag("settings_contact_instagram")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AlternateEmail,
                                            contentDescription = "Instagram",
                                            tint = ClawRedBright,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Instagram: @magisk_vivek",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ClawWhite
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = "Open Instagram profile",
                                        tint = ClawTextSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ClawSurface),
        border = BorderStroke(1.dp, ClawBorder),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = ClawRedBright)
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = ClawWhite)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = ClawTextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ClawWhite,
                checkedTrackColor = ClawRed,
                uncheckedThumbColor = ClawTextSecondary,
                uncheckedTrackColor = ClawSurfaceHigh
            )
        )
    }
}

@Composable
private fun MsPresetPicker(
    title: String,
    subtitle: String,
    selectedMs: Int,
    defaultPresets: List<Int>,
    customPresets: List<Int>,
    onSelect: (Int) -> Unit,
    onAddCustom: (Int) -> Unit,
    onRemoveCustom: (Int) -> Unit,
    tagPrefix: String
) {
    var customInput by remember { mutableStateOf("") }
    var inputError by remember { mutableStateOf<String?>(null) }
    val allPresets = remember(defaultPresets, customPresets) {
        (defaultPresets + customPresets).distinct().sorted()
    }

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = ClawWhite)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = ClawTextSecondary)
            }
            Text(
                text = "$selectedMs ms",
                style = MaterialTheme.typography.titleLarge,
                color = TelemetryOriginalCenter
            )
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(allPresets, key = { "${tagPrefix}_$it" }) { ms ->
                val isCustom = ms in customPresets
                val isSelected = ms == selectedMs
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelect(ms) },
                    label = {
                        Text(
                            text = "$ms ms",
                            style = MaterialTheme.typography.labelLarge
                        )
                    },
                    trailingIcon = if (isCustom) {
                        {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Remove $ms ms",
                                modifier = Modifier
                                    .size(16.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ClawRed,
                        selectedLabelColor = ClawWhite,
                        selectedTrailingIconColor = ClawWhite,
                        containerColor = ClawSurfaceHigh,
                        labelColor = ClawTextSecondary,
                        iconColor = ClawTextSecondary
                    ),
                    modifier = Modifier.testTag("master_${tagPrefix}_chip_$ms")
                )
            }
        }

        if (customPresets.isNotEmpty() && selectedMs in customPresets) {
            Text(
                text = "Custom preset $selectedMs ms selected — tap × beside ADD to remove",
                style = MaterialTheme.typography.labelSmall,
                color = ClawRedBright,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customInput,
                onValueChange = { raw ->
                    customInput = raw.filter { it.isDigit() }.take(4)
                    inputError = null
                },
                singleLine = true,
                placeholder = { Text("Custom ms (100–5000)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ClawRed,
                    unfocusedBorderColor = ClawBorderStrong,
                    focusedTextColor = ClawWhite,
                    unfocusedTextColor = ClawWhite
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("master_${tagPrefix}_custom_input")
            )
            Button(
                onClick = {
                    val parsed = customInput.toIntOrNull()
                    if (parsed == null || parsed !in SettingsRepository.MIN_CUSTOM_MS..SettingsRepository.MAX_CUSTOM_MS) {
                        inputError = "Enter ${SettingsRepository.MIN_CUSTOM_MS}–${SettingsRepository.MAX_CUSTOM_MS} ms"
                    } else {
                        onAddCustom(parsed)
                        customInput = ""
                        inputError = null
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("master_${tagPrefix}_add_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("ADD", style = MaterialTheme.typography.labelLarge)
            }
            if (selectedMs in customPresets) {
                IconButton(
                    onClick = { onRemoveCustom(selectedMs) },
                    modifier = Modifier.testTag("master_${tagPrefix}_delete_custom_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Remove custom $selectedMs ms preset",
                        tint = ClawRedBright,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        inputError?.let {
            Text(text = it, style = MaterialTheme.typography.labelSmall, color = ClawRedBright)
        }
    }
}

