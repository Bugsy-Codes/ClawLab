package com.example.data.recording

import com.example.data.analysis.AnalysisEngine
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.LayoutModel
import com.example.data.model.LayoutSnapshot
import com.example.data.model.RecordedClick
import com.example.data.repository.ClawLabRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

enum class RecordingStatus {
    IDLE,
    RECORDING,
    STOPPED
}

data class RecordingState(
    val status: RecordingStatus = RecordingStatus.IDLE,
    val layout: LayoutModel? = null,
    val clicks: List<RecordedClick> = emptyList(),
    val elapsedMs: Long = 0L,
    val startedAtEpochMs: Long = 0L,
    val lastSavedSessionId: String? = null
) {
    val hasUnsavedData: Boolean get() = clicks.isNotEmpty() && status != RecordingStatus.IDLE
    val totalTaps: Int get() = clicks.size
}

/**
 * Shared state holder connecting the in-app Landscape Practice & Record Canvas
 * and the system FloatingOverlayService so START / STOP / SAVE / CLOSE stay perfectly synced.
 *
 * Strictly records genuine user ACTION_DOWN tap coordinates without any simulated or fake events.
 */
class RecordingSessionManager(
    private val repository: ClawLabRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var timerJob: Job? = null

    private val _state = MutableStateFlow(RecordingState())
    val state: StateFlow<RecordingState> = _state.asStateFlow()

    private val _overlayRunning = MutableStateFlow(false)
    val overlayRunning: StateFlow<Boolean> = _overlayRunning.asStateFlow()

    private val _overlayExpanded = MutableStateFlow(false)
    val overlayExpanded: StateFlow<Boolean> = _overlayExpanded.asStateFlow()

    fun setOverlayRunning(running: Boolean) {
        _overlayRunning.value = running
        if (!running) _overlayExpanded.value = false
    }

    fun setOverlayExpanded(expanded: Boolean) {
        _overlayExpanded.value = expanded
    }

    fun selectLayoutIfIdle(layout: LayoutModel) {
        if (_state.value.status == RecordingStatus.IDLE) {
            _state.update { it.copy(layout = layout, lastSavedSessionId = null) }
        }
    }

    fun start(layout: LayoutModel) {
        timerJob?.cancel()
        val now = System.currentTimeMillis()
        _state.value = RecordingState(
            status = RecordingStatus.RECORDING,
            layout = layout,
            clicks = emptyList(),
            elapsedMs = 0L,
            startedAtEpochMs = now,
            lastSavedSessionId = null
        )
        startTimer(0L, now)
    }

    fun resumeIfStopped() {
        val current = _state.value
        if (current.status == RecordingStatus.STOPPED && current.layout != null) {
            timerJob?.cancel()
            val baseElapsed = current.elapsedMs
            val now = System.currentTimeMillis()
            _state.update { it.copy(status = RecordingStatus.RECORDING) }
            startTimer(baseElapsed, now)
        }
    }

    private fun startTimer(baseElapsed: Long, segmentStartEpoch: Long) {
        timerJob = scope.launch {
            while (true) {
                delay(200L)
                _state.update { s ->
                    if (s.status == RecordingStatus.RECORDING) {
                        s.copy(elapsedMs = baseElapsed + (System.currentTimeMillis() - segmentStartEpoch))
                    } else s
                }
            }
        }
    }

    fun recordTap(normalizedX: Float, normalizedY: Float) {
        val current = _state.value
        if (current.status != RecordingStatus.RECORDING) return
        val clampedX = normalizedX.coerceIn(0f, 1f)
        val clampedY = normalizedY.coerceIn(0f, 1f)
        val click = RecordedClick(
            x = clampedX,
            y = clampedY,
            timestampMs = System.currentTimeMillis()
        )
        _state.update { it.copy(clicks = it.clicks + click) }
    }

    fun stop() {
        timerJob?.cancel()
        timerJob = null
        _state.update { current ->
            if (current.status == RecordingStatus.RECORDING) {
                current.copy(status = RecordingStatus.STOPPED)
            } else {
                current
            }
        }
    }

    suspend fun saveSession(
        sessionName: String,
        screenWidthPx: Int,
        screenHeightPx: Int
    ): AnalysisSessionModel? {
        val current = _state.value
        val layout = current.layout ?: return null
        if (current.clicks.isEmpty()) return null

        timerJob?.cancel()
        timerJob = null

        val w = if (screenWidthPx > 0) screenWidthPx else layout.screenWidthPx
        val h = if (screenHeightPx > 0) screenHeightPx else layout.screenHeightPx
        val aspect = AnalysisEngine.safeAspectRatio(w, h)

        val snapshot = LayoutSnapshot(
            layoutId = layout.id,
            layoutName = layout.name,
            screenWidthPx = w,
            screenHeightPx = h,
            orientation = "LANDSCAPE",
            controls = layout.controls,
            backgroundImagePath = layout.backgroundImagePath,
            bgFillBounds = layout.bgFillBounds
        )
        val stats = AnalysisEngine.analyze(
            controls = layout.controls,
            clicks = current.clicks,
            aspect = aspect
        )
        val session = AnalysisSessionModel(
            id = UUID.randomUUID().toString(),
            layoutId = layout.id,
            layoutName = layout.name,
            sessionName = sessionName.ifBlank { "${layout.name} Session" },
            createdAt = System.currentTimeMillis(),
            durationMs = current.elapsedMs,
            totalClicks = current.clicks.size,
            screenWidthPx = w,
            screenHeightPx = h,
            layoutSnapshot = snapshot,
            clicks = current.clicks,
            buttonStats = stats
        )
        repository.saveSession(session)
        _state.value = RecordingState(
            status = RecordingStatus.IDLE,
            layout = layout,
            clicks = emptyList(),
            elapsedMs = 0L,
            startedAtEpochMs = 0L,
            lastSavedSessionId = session.id
        )
        return session
    }

    fun discardAndReset() {
        timerJob?.cancel()
        timerJob = null
        val keptLayout = _state.value.layout
        _state.value = RecordingState(
            status = RecordingStatus.IDLE,
            layout = keptLayout
        )
    }
}
