package com.example.ui.screens.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UnfoldLess
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.data.local.BackgroundImageStore
import com.example.data.model.ControlCategory
import com.example.data.model.ControlElement
import com.example.data.model.ControlShape
import com.example.data.model.ControlType
import com.example.data.model.LayoutModel
import com.example.data.preferences.AppSettings
import kotlinx.coroutines.launch
import com.example.ui.components.BattlefieldBackdrop
import com.example.ui.components.LockLandscapeImmersive
import com.example.ui.components.icon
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
import com.example.ui.theme.TelemetryOriginalCenter
import java.util.UUID
import kotlin.math.roundToInt

private const val MIN_SIZE_FRACTION = 0.06f
private const val MAX_SIZE_FRACTION = 0.42f
private const val SIZE_STEP = 0.015f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LayoutEditorScreen(
    existingLayout: LayoutModel?,
    settings: AppSettings,
    onSaveLayout: (LayoutModel) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    LockLandscapeImmersive()

    var layoutId by remember(existingLayout) {
        mutableStateOf(existingLayout?.id ?: UUID.randomUUID().toString())
    }
    var layoutName by remember(existingLayout) {
        mutableStateOf(existingLayout?.name ?: "")
    }
    var controls by remember(existingLayout) {
        mutableStateOf(existingLayout?.controls ?: emptyList())
    }
    var selectedId by remember { mutableStateOf<String?>(null) }
    var hasUnsavedChanges by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showPaletteSheet by remember { mutableStateOf(false) }
    var showBackgroundSheet by remember { mutableStateOf(false) }
    var showSaveDialog by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<ControlElement?>(null) }
    var showGrid by remember(settings.showGridInEditor) { mutableStateOf(settings.showGridInEditor) }
    var snapToGrid by remember(settings.snapToGrid) { mutableStateOf(settings.snapToGrid) }

    var backgroundImagePath by remember(existingLayout) {
        mutableStateOf(existingLayout?.backgroundImagePath)
    }
    var bgFillBounds by remember(existingLayout) {
        mutableStateOf(existingLayout?.bgFillBounds ?: true)
    }
    var localBgDim by remember(settings.bgDimOpacity) {
        mutableFloatStateOf(settings.bgDimOpacity)
    }

    val screenshotPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val imported = BackgroundImageStore.importScreenshot(context, layoutId, uri)
                if (imported != null) {
                    backgroundImagePath = imported
                    localBgDim = 0.15f // Lighter dim so user can clearly trace their BGMI screenshot
                    hasUnsavedChanges = true
                }
            }
        }
    }

    var canvasWidthPx by remember { mutableIntStateOf(0) }
    var canvasHeightPx by remember { mutableIntStateOf(0) }

    // Movable toolbar & inspector offsets so users can place buttons along top/bottom edges
    var toolbarOffsetX by remember { mutableFloatStateOf(0f) }
    var toolbarOffsetY by remember { mutableFloatStateOf(0f) }
    var toolbarWidthPx by remember { mutableIntStateOf(0) }
    var toolbarHeightPx by remember { mutableIntStateOf(0) }
    var toolbarCollapsed by remember { mutableStateOf(false) }

    var inspectorOffsetX by remember { mutableFloatStateOf(0f) }
    var inspectorOffsetY by remember { mutableFloatStateOf(0f) }
    var inspectorWidthPx by remember { mutableIntStateOf(0) }
    var inspectorHeightPx by remember { mutableIntStateOf(0) }

    val selectedControl = remember(controls, selectedId) {
        controls.find { it.id == selectedId }
    }

    LaunchedEffect(existingLayout) {
        if (existingLayout == null && controls.isEmpty()) {
            // Keep canvas genuinely clean so user creates their own layout (or picks starter inside palette)
        }
    }

    fun updateControl(id: String, transform: (ControlElement) -> ControlElement) {
        controls = controls.map { if (it.id == id) transform(it) else it }
        hasUnsavedChanges = true
    }

    fun addControl(type: ControlType) {
        val count = controls.count { it.type == type }
        val offsetStep = (count % 5) * 0.045f
        val baseCx = when {
            type == ControlType.LEFT_JOYSTICK -> 0.18f
            type == ControlType.RIGHT_JOYSTICK -> 0.80f
            type == ControlType.MAP -> 0.90f
            else -> 0.50f + offsetStep
        }
        val baseCy = when {
            type == ControlType.LEFT_JOYSTICK -> 0.70f
            type == ControlType.RIGHT_JOYSTICK -> 0.70f
            type == ControlType.MAP -> 0.14f
            else -> 0.50f + offsetStep
        }
        val newEl = ControlElement(
            id = UUID.randomUUID().toString(),
            type = type,
            label = if (type == ControlType.CUSTOM && count > 0) "BTN ${count + 1}" else type.shortLabel,
            centerX = baseCx.coerceIn(0.08f, 0.92f),
            centerY = baseCy.coerceIn(0.10f, 0.90f),
            sizeFraction = type.defaultSizeFraction,
            alpha = 0.85f,
            shape = type.defaultShape,
            aspectRatio = type.defaultAspectRatio
        )
        controls = controls + newEl
        selectedId = newEl.id
        hasUnsavedChanges = true
        showPaletteSheet = false
    }

    fun deleteControl(id: String) {
        controls = controls.filterNot { it.id == id }
        if (selectedId == id) selectedId = null
        hasUnsavedChanges = true
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ClawBlack)
            .onSizeChanged { size ->
                canvasWidthPx = size.width
                canvasHeightPx = size.height
            }
            .pointerInput(Unit) {
                detectTapGestures {
                    selectedId = null
                }
            }
    ) {
        // 1. Simulated BGMI Tactical Battlefield or Custom Screenshot Background
        BattlefieldBackdrop(
            dimOpacity = localBgDim,
            customImagePath = backgroundImagePath,
            fillBounds = bgFillBounds,
            modifier = Modifier.fillMaxSize()
        )

        // 2. Optional alignment grid & center reticle
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            if (showGrid) {
                val step = 0.05f
                val gridColor = Color.White.copy(alpha = 0.08f)
                val majorColor = Color.White.copy(alpha = 0.16f)
                for (i in 1 until 20) {
                    val x = w * (i * step)
                    drawLine(if (i % 5 == 0) majorColor else gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = if (i == 10) 1.5f else 1f)
                    val y = h * (i * step)
                    drawLine(if (i % 5 == 0) majorColor else gridColor, Offset(0f, y), Offset(w, y), strokeWidth = if (i == 10) 1.5f else 1f)
                }
            }
            if (settings.showCenterCrosshair) {
                val cx = w / 2f
                val cy = h / 2f
                val c = Color.White.copy(alpha = 0.35f)
                drawLine(c, Offset(cx - 18f, cy), Offset(cx - 5f, cy), 2f)
                drawLine(c, Offset(cx + 5f, cy), Offset(cx + 18f, cy), 2f)
                drawLine(c, Offset(cx, cy - 18f), Offset(cx, cy - 5f), 2f)
                drawLine(c, Offset(cx, cy + 5f), Offset(cx, cy + 18f), 2f)
                drawCircle(ClawRedBright.copy(alpha = 0.8f), radius = 2.5f, center = Offset(cx, cy))
            }
        }

        // 3. Draggable & Resizable HUD Controls Layer
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val areaW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
            val areaH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
            val shortSide = minOf(areaW, areaH)

            controls.forEach { control ->
                val isSelected = control.id == selectedId
                val heightPx = (control.sizeFraction * shortSide).coerceAtLeast(48f)
                val widthPx = if (control.shape == ControlShape.CIRCLE) {
                    heightPx
                } else {
                    heightPx * control.aspectRatio
                }

                // Exact center-preserving placement!
                val offsetX = (control.centerX * areaW - widthPx / 2f).roundToInt()
                val offsetY = (control.centerY * areaH - heightPx / 2f).roundToInt()

                val currentControl by rememberUpdatedState(control)
                val currentSnap by rememberUpdatedState(snapToGrid)

                Box(
                    modifier = Modifier
                        .offset { IntOffset(offsetX, offsetY) }
                        .size(
                            width = with(density) { widthPx.toDp() },
                            height = with(density) { heightPx.toDp() }
                        )
                        .zIndex(if (isSelected) 10f else 1f)
                        .pointerInput(control.id) {
                            detectTapGestures {
                                selectedId = control.id
                            }
                        }
                        .pointerInput(control.id, areaW, areaH) {
                            detectDragGestures(
                                onDragStart = { selectedId = control.id },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    val dx = dragAmount.x / areaW
                                    val dy = dragAmount.y / areaH
                                    var nextX = (currentControl.centerX + dx).coerceIn(0.03f, 0.97f)
                                    var nextY = (currentControl.centerY + dy).coerceIn(0.04f, 0.96f)
                                    if (currentSnap) {
                                        nextX = (nextX * 40f).roundToInt() / 40f
                                        nextY = (nextY * 40f).roundToInt() / 40f
                                    }
                                    updateControl(control.id) {
                                        it.copy(centerX = nextX, centerY = nextY)
                                    }
                                }
                            )
                        }
                ) {
                    EditableControlVisual(
                        control = control,
                        isSelected = isSelected,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // 4. Empty Canvas Hint
        if (controls.isEmpty()) {
            Surface(
                color = ClawBlack.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, ClawBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "EMPTY HUD CANVAS",
                        style = MaterialTheme.typography.titleLarge,
                        color = ClawWhite
                    )
                    Text(
                        text = "Tap + ADD CONTROL to place buttons & joysticks, or load a starter preset inside the panel.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClawTextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 320.dp)
                    )
                }
            }
        }

        // 5. Movable & Collapsible Editor Toolbar (drag anywhere so top-edge buttons stay accessible!)
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
                .offset { IntOffset(toolbarOffsetX.roundToInt(), toolbarOffsetY.roundToInt()) }
                .onSizeChanged {
                    toolbarWidthPx = it.width
                    toolbarHeightPx = it.height
                }
                .zIndex(20f)
                .pointerInput(canvasWidthPx, canvasHeightPx, toolbarWidthPx, toolbarHeightPx) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val maxAbsX = ((canvasWidthPx - toolbarWidthPx) / 2f).coerceAtLeast(0f)
                        val maxY = (canvasHeightPx - toolbarHeightPx - 16f).coerceAtLeast(0f)
                        toolbarOffsetX = (toolbarOffsetX + dragAmount.x).coerceIn(-maxAbsX, maxAbsX)
                        toolbarOffsetY = (toolbarOffsetY + dragAmount.y).coerceIn(0f, maxY)
                    }
                }
        ) {
            if (toolbarCollapsed) {
                Surface(
                    onClick = { toolbarCollapsed = false },
                    color = ClawRed,
                    shape = CircleShape,
                    border = BorderStroke(1.5.dp, ClawWhite),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("editor_toolbar_expand_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragIndicator,
                            contentDescription = "Drag toolbar",
                            tint = ClawWhite.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = "Expand editor toolbar",
                            tint = ClawWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "TOOLS (${controls.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ClawWhite
                        )
                    }
                }
            } else {
                Surface(
                    color = ClawBlack.copy(alpha = 0.86f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ClawBorderStrong),
                    modifier = Modifier.testTag("editor_movable_toolbar")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragIndicator,
                            contentDescription = "Drag to move toolbar",
                            tint = ClawTextSecondary,
                            modifier = Modifier
                                .padding(start = 2.dp)
                                .size(20.dp)
                        )

                        IconButton(
                            onClick = {
                                if (hasUnsavedChanges) showDiscardDialog = true else onBack()
                            },
                            modifier = Modifier.testTag("editor_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = ClawWhite,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.padding(end = 4.dp)) {
                            Text(
                                text = layoutName.ifBlank { "New Custom Layout" },
                                style = MaterialTheme.typography.labelLarge,
                                color = ClawWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 128.dp)
                            )
                            Text(
                                text = "${controls.size} controls • drag bar",
                                style = MaterialTheme.typography.labelSmall,
                                color = ClawTextSecondary
                            )
                        }

                        IconButton(
                            onClick = { showBackgroundSheet = true },
                            modifier = Modifier.testTag("editor_custom_bg_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = "Custom background screenshot",
                                tint = if (backgroundImagePath != null) ClawRedBright else ClawTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = { showGrid = !showGrid },
                            modifier = Modifier.testTag("editor_toggle_grid_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.GridOn,
                                contentDescription = "Toggle grid",
                                tint = if (showGrid) ClawRedBright else ClawTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        OutlinedButton(
                            onClick = { showPaletteSheet = true },
                            border = BorderStroke(1.dp, ClawBorderStrong),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = ClawSurfaceHigh.copy(alpha = 0.9f),
                                contentColor = ClawWhite
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_add_control_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, tint = ClawRedBright, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("ADD", style = MaterialTheme.typography.labelLarge)
                        }

                        Button(
                            onClick = { showSaveDialog = true },
                            enabled = controls.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ClawRed,
                                contentColor = ClawWhite,
                                disabledContainerColor = ClawSurfaceHigh,
                                disabledContentColor = ClawTextMuted
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_save_layout_button")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("SAVE", style = MaterialTheme.typography.labelLarge)
                        }

                        IconButton(
                            onClick = { toolbarCollapsed = true },
                            modifier = Modifier.testTag("editor_toolbar_collapse_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.UnfoldLess,
                                contentDescription = "Minimize toolbar",
                                tint = ClawTextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 6. Movable Selected Control Inspector Bar (Resize +/- preserving center, Transparency, Rename, Remove)
        selectedControl?.let { sel ->
            Surface(
                color = ClawBlack.copy(alpha = 0.90f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ClawRed.copy(alpha = 0.8f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
                    .offset { IntOffset(inspectorOffsetX.roundToInt(), inspectorOffsetY.roundToInt()) }
                    .onSizeChanged {
                        inspectorWidthPx = it.width
                        inspectorHeightPx = it.height
                    }
                    .zIndex(20f)
                    .pointerInput(canvasWidthPx, canvasHeightPx, inspectorWidthPx, inspectorHeightPx) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            val maxAbsX = ((canvasWidthPx - inspectorWidthPx) / 2f).coerceAtLeast(0f)
                            val minY = -(canvasHeightPx - inspectorHeightPx - 20f).coerceAtLeast(0f)
                            inspectorOffsetX = (inspectorOffsetX + dragAmount.x).coerceIn(-maxAbsX, maxAbsX)
                            inspectorOffsetY = (inspectorOffsetY + dragAmount.y).coerceIn(minY, 0f)
                        }
                    }
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = "Drag to move inspector",
                        tint = ClawTextSecondary,
                        modifier = Modifier.size(20.dp)
                    )

                    // Label + Center Coords
                    Column(modifier = Modifier.widthIn(min = 84.dp, max = 124.dp)) {
                        Text(
                            text = sel.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = ClawWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "X:${(sel.centerX * 100).roundToInt()}% Y:${(sel.centerY * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = TelemetryOriginalCenter
                        )
                    }

                    // Size - / +
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClawSurfaceHigh)
                    ) {
                        IconButton(
                            onClick = {
                                updateControl(sel.id) {
                                    it.copy(sizeFraction = (it.sizeFraction - SIZE_STEP).coerceAtLeast(MIN_SIZE_FRACTION))
                                }
                            },
                            modifier = Modifier.testTag("editor_size_minus_button")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Decrease size", tint = ClawWhite, modifier = Modifier.size(20.dp))
                        }
                        Text(
                            text = "${(sel.sizeFraction * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = ClawWhite
                        )
                        IconButton(
                            onClick = {
                                updateControl(sel.id) {
                                    it.copy(sizeFraction = (it.sizeFraction + SIZE_STEP).coerceAtMost(MAX_SIZE_FRACTION))
                                }
                            },
                            modifier = Modifier.testTag("editor_size_plus_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Increase size", tint = ClawWhite, modifier = Modifier.size(20.dp))
                        }
                    }

                    // Transparency slider
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.width(148.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, tint = ClawTextSecondary, modifier = Modifier.size(16.dp))
                        Slider(
                            value = sel.alpha,
                            onValueChange = { newAlpha ->
                                updateControl(sel.id) { it.copy(alpha = newAlpha) }
                            },
                            valueRange = 0.15f..1.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = ClawRedBright,
                                activeTrackColor = ClawRed,
                                inactiveTrackColor = ClawSurfaceHigh
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_alpha_slider")
                        )
                    }

                    // Rename Label
                    IconButton(
                        onClick = { renameTarget = sel },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClawSurfaceHigh)
                            .testTag("editor_rename_control_button")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Rename button", tint = ClawWhite, modifier = Modifier.size(18.dp))
                    }

                    // Delete Button
                    IconButton(
                        onClick = { deleteControl(sel.id) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(ClawRedContainer)
                            .testTag("editor_delete_control_button")
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Remove button", tint = ClawRedBright, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }

    // Add Control Modal Sheet
    if (showPaletteSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var activeCategory by remember { mutableStateOf(ControlCategory.COMBAT) }
        val filteredTypes = remember(activeCategory) {
            ControlType.entries.filter { it.category == activeCategory }
        }

        ModalBottomSheet(
            onDismissRequest = { showPaletteSheet = false },
            sheetState = sheetState,
            containerColor = ClawSurface,
            contentColor = ClawWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("ADD BGMI CONTROL", style = MaterialTheme.typography.titleLarge, color = ClawWhite)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                controls = ControlPresets.twoThumbBasic()
                                selectedId = null
                                hasUnsavedChanges = true
                                showPaletteSheet = false
                            },
                            border = BorderStroke(1.dp, ClawBorderStrong),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("2-THUMB PRESET", style = MaterialTheme.typography.labelSmall, color = ClawWhite)
                        }
                        OutlinedButton(
                            onClick = {
                                controls = ControlPresets.fourFingerClaw()
                                selectedId = null
                                hasUnsavedChanges = true
                                showPaletteSheet = false
                            },
                            border = BorderStroke(1.dp, ClawRed.copy(alpha = 0.7f)),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("4-FINGER CLAW", style = MaterialTheme.typography.labelSmall, color = ClawRedBright)
                        }
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ControlCategory.entries) { cat ->
                        FilterChip(
                            selected = cat == activeCategory,
                            onClick = { activeCategory = cat },
                            label = { Text(cat.displayName, style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClawRed,
                                selectedLabelColor = ClawWhite,
                                containerColor = ClawSurfaceHigh,
                                labelColor = ClawTextSecondary
                            )
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 120.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                ) {
                    items(filteredTypes) { type ->
                        Surface(
                            color = ClawSurfaceHigh,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (type.isJoystick || type == ControlType.FIRE) ClawRed.copy(alpha = 0.5f) else ClawBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .clickable { addControl(type) }
                                .testTag("palette_add_${type.name.lowercase()}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(horizontal = 10.dp)
                            ) {
                                Icon(
                                    imageVector = type.icon(),
                                    contentDescription = null,
                                    tint = if (type == ControlType.FIRE || type.isJoystick) ClawRedBright else ClawWhite,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = type.displayName,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ClawWhite,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Custom Background Screenshot Sheet (Zero-Permission Android Photo Picker)
    if (showBackgroundSheet) {
        val bgSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showBackgroundSheet = false },
            sheetState = bgSheetState,
            containerColor = ClawSurface,
            contentColor = ClawWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "REFERENCE BACKGROUND SCREENSHOT",
                    style = MaterialTheme.typography.titleLarge,
                    color = ClawWhite
                )
                Text(
                    text = "Pick a screenshot of your BGMI control layout to trace buttons and joysticks accurately. Saved with this layout.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ClawTextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            screenshotPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("editor_pick_screenshot_button")
                    ) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (backgroundImagePath == null) "PICK SCREENSHOT" else "CHANGE IMAGE",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (backgroundImagePath != null) {
                        OutlinedButton(
                            onClick = {
                                backgroundImagePath = null
                                localBgDim = settings.bgDimOpacity
                                hasUnsavedChanges = true
                            },
                            border = BorderStroke(1.dp, ClawBorderStrong),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("editor_clear_screenshot_button")
                        ) {
                            Text("REMOVE", style = MaterialTheme.typography.labelLarge, color = ClawRedBright)
                        }
                    }
                }

                if (backgroundImagePath != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Image Scaling:",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ClawTextSecondary
                        )
                        FilterChip(
                            selected = bgFillBounds,
                            onClick = {
                                bgFillBounds = true
                                hasUnsavedChanges = true
                            },
                            label = { Text("Stretch Full Screen", style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClawRed,
                                selectedLabelColor = ClawWhite,
                                containerColor = ClawSurfaceHigh,
                                labelColor = ClawTextSecondary
                            )
                        )
                        FilterChip(
                            selected = !bgFillBounds,
                            onClick = {
                                bgFillBounds = false
                                hasUnsavedChanges = true
                            },
                            label = { Text("Original Ratio (Fit)", style = MaterialTheme.typography.labelLarge) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ClawRed,
                                selectedLabelColor = ClawWhite,
                                containerColor = ClawSurfaceHigh,
                                labelColor = ClawTextSecondary
                            )
                        )
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Background Dim", style = MaterialTheme.typography.bodyMedium, color = ClawWhite)
                        Text("${(localBgDim * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, color = ClawTextSecondary)
                    }
                    Slider(
                        value = localBgDim,
                        onValueChange = { localBgDim = it },
                        valueRange = 0f..0.75f,
                        colors = SliderDefaults.colors(
                            thumbColor = ClawRedBright,
                            activeTrackColor = ClawRed,
                            inactiveTrackColor = ClawSurfaceHigh
                        ),
                        modifier = Modifier.testTag("editor_bg_dim_slider")
                    )
                }
            }
        }
    }

    // Save Layout Dialog
    if (showSaveDialog) {
        var nameInput by remember(layoutName) { mutableStateOf(layoutName) }
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = ClawSurfaceHigh,
            title = { Text("SAVE LAYOUT", style = MaterialTheme.typography.titleLarge, color = ClawWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Saves ${controls.size} controls, boundaries, transparency, and landscape screen calibration (${canvasWidthPx}×${canvasHeightPx}).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ClawTextSecondary
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        singleLine = true,
                        label = { Text("Layout Name") },
                        placeholder = { Text("e.g. 4-Finger Claw Pro") },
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
                            .testTag("save_layout_name_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val finalName = nameInput.trim().ifBlank { "Custom Layout" }
                        val now = System.currentTimeMillis()
                        val model = LayoutModel(
                            id = layoutId,
                            name = finalName,
                            screenWidthPx = canvasWidthPx.coerceAtLeast(1920),
                            screenHeightPx = canvasHeightPx.coerceAtLeast(1080),
                            orientation = "LANDSCAPE",
                            controls = controls,
                            createdAt = existingLayout?.createdAt ?: now,
                            updatedAt = now,
                            backgroundImagePath = backgroundImagePath,
                            bgFillBounds = bgFillBounds
                        )
                        layoutName = finalName
                        hasUnsavedChanges = false
                        showSaveDialog = false
                        onSaveLayout(model)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed),
                    modifier = Modifier.testTag("confirm_save_layout_button")
                ) {
                    Text("SAVE LAYOUT", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("CANCEL", color = ClawTextSecondary)
                }
            }
        )
    }

    // Rename Control Dialog
    renameTarget?.let { target ->
        var labelInput by remember(target) { mutableStateOf(target.label) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = ClawSurfaceHigh,
            title = { Text("EDIT LABEL", style = MaterialTheme.typography.titleLarge, color = ClawWhite) },
            text = {
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { if (it.length <= 12) labelInput = it },
                    singleLine = true,
                    label = { Text("Control Label") },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ClawRed,
                        unfocusedBorderColor = ClawBorderStrong,
                        focusedTextColor = ClawWhite,
                        unfocusedTextColor = ClawWhite
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        updateControl(target.id) {
                            it.copy(label = labelInput.trim().ifBlank { it.type.shortLabel })
                        }
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed)
                ) {
                    Text("APPLY", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("CANCEL", color = ClawTextSecondary)
                }
            }
        )
    }

    // Discard Unsaved Changes Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            containerColor = ClawSurfaceHigh,
            title = { Text("Discard Changes?", style = MaterialTheme.typography.titleLarge, color = ClawWhite) },
            text = {
                Text("You have unsaved changes to this layout. Leave without saving?", color = ClawTextSecondary)
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ClawRed)
                ) {
                    Text("DISCARD", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("KEEP EDITING", color = ClawWhite)
                }
            }
        )
    }
}

@Composable
private fun EditableControlVisual(
    control: ControlElement,
    isSelected: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = when {
        isSelected -> ClawRedBright
        control.type == ControlType.FIRE -> ClawRed.copy(alpha = control.alpha.coerceAtLeast(0.45f))
        else -> Color.White.copy(alpha = control.alpha.coerceAtLeast(0.45f))
    }
    val fillColor = when {
        control.type == ControlType.FIRE -> ClawRed.copy(alpha = control.alpha * 0.28f)
        control.type.isJoystick -> Color.Black.copy(alpha = control.alpha * 0.35f)
        else -> Color.Black.copy(alpha = control.alpha * 0.48f)
    }
    val shape = if (control.shape == ControlShape.CIRCLE) CircleShape else RoundedCornerShape(10.dp)

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(shape)
            .background(fillColor)
            .border(
                width = if (isSelected) 2.5.dp else 1.5.dp,
                color = borderColor,
                shape = shape
            )
    ) {
        if (control.type.isJoystick) {
            // Circular joystick boundary + cardinal ticks + inner thumb puck
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.minDimension / 2f
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    color = Color.White.copy(alpha = control.alpha * 0.35f),
                    radius = r * 0.85f,
                    center = c,
                    style = Stroke(width = 1.5f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f)))
                )
                // Inner thumb puck
                drawCircle(
                    color = Color.White.copy(alpha = control.alpha * 0.30f),
                    radius = r * 0.34f,
                    center = c
                )
                drawCircle(
                    color = if (isSelected) ClawRedBright else Color.White.copy(alpha = control.alpha * 0.75f),
                    radius = r * 0.34f,
                    center = c,
                    style = Stroke(width = 2f)
                )
                // Cardinal ticks
                drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x, c.y - r * 0.9f), Offset(c.x, c.y - r * 0.7f), 2f)
                drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x, c.y + r * 0.7f), Offset(c.x, c.y + r * 0.9f), 2f)
                drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x - r * 0.9f, c.y), Offset(c.x - r * 0.7f, c.y), 2f)
                drawLine(Color.White.copy(alpha = 0.5f), Offset(c.x + r * 0.7f, c.y), Offset(c.x + r * 0.9f, c.y), 2f)
            }
            Text(
                text = control.label,
                style = MaterialTheme.typography.labelSmall,
                color = ClawWhite.copy(alpha = control.alpha.coerceAtLeast(0.6f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(4.dp)
            ) {
                Icon(
                    imageVector = control.type.icon(),
                    contentDescription = control.label,
                    tint = if (control.type == ControlType.FIRE) ClawRedBright else ClawWhite.copy(alpha = control.alpha.coerceAtLeast(0.6f)),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = control.label,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                    color = ClawWhite.copy(alpha = control.alpha.coerceAtLeast(0.65f)),
                    maxLines = 1,
                    overflow = TextOverflow.Clip
                )
            }
        }

        if (isSelected) {
            // Exact center point marker
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(TelemetryOriginalCenter, radius = 3.5f, center = c)
            }
        }
    }
}
