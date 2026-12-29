package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.analysis.AnalysisEngine
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.LayoutModel
import com.example.data.model.LayoutSnapshot
import com.example.data.model.RecordedClick
import com.example.data.preferences.AppSettings
import com.example.data.recording.RecordingState
import com.example.shizuku.ShizukuUiState
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class MainViewModel(private val container: AppContainer) : ViewModel() {

    val layouts: StateFlow<List<LayoutModel>> = container.repository.allLayouts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val sessions: StateFlow<List<AnalysisSessionModel>> = container.repository.allSessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settings: StateFlow<AppSettings> = container.settingsRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettings())

    val recordingState: StateFlow<RecordingState> = container.recordingManager.state
    val overlayRunning: StateFlow<Boolean> = container.recordingManager.overlayRunning
    val shizukuState: StateFlow<ShizukuUiState> = container.shizukuManager.state

    fun refreshShizuku() = container.shizukuManager.refreshStatus()
    fun requestShizukuPermission() = container.shizukuManager.requestPermission()
    fun detectShizukuTouchDevice() = container.shizukuManager.bindAndDetect()
    fun setShizukuPanelPortrait(isPortrait: Boolean) = container.shizukuManager.setPanelIsPortrait(isPortrait)

    fun saveLayout(layout: LayoutModel, onDone: (LayoutModel) -> Unit = {}) {
        viewModelScope.launch {
            container.repository.saveLayout(layout)
            container.settingsRepository.setActiveLayoutId(layout.id)
            container.recordingManager.selectLayoutIfIdle(layout)
            onDone(layout)
        }
    }

    fun deleteLayout(id: String) {
        viewModelScope.launch {
            container.repository.deleteLayout(id)
            if (settings.value.activeLayoutId == id) {
                container.settingsRepository.setActiveLayoutId(null)
            }
        }
    }

    fun selectActiveLayout(layout: LayoutModel) {
        viewModelScope.launch {
            container.settingsRepository.setActiveLayoutId(layout.id)
            container.recordingManager.selectLayoutIfIdle(layout)
        }
    }

    fun startRecording(layout: LayoutModel) {
        viewModelScope.launch {
            container.settingsRepository.setActiveLayoutId(layout.id)
            container.recordingManager.start(layout)
        }
    }

    fun stopRecording() {
        container.recordingManager.stop()
    }

    fun recordTap(nx: Float, ny: Float) {
        container.recordingManager.recordTap(nx, ny)
    }

    fun saveRecordingSession(
        sessionName: String,
        widthPx: Int,
        heightPx: Int,
        onSaved: (AnalysisSessionModel) -> Unit
    ) {
        viewModelScope.launch {
            val saved = container.recordingManager.saveSession(sessionName, widthPx, heightPx)
            if (saved != null) onSaved(saved)
        }
    }

    fun discardRecording() {
        container.recordingManager.discardAndReset()
    }

    fun deleteSession(id: String) {
        viewModelScope.launch {
            container.repository.deleteSession(id)
        }
    }

    fun setDotSize(dp: Float) = viewModelScope.launch { container.settingsRepository.setDotSizeDp(dp) }
    fun setShowDotsLive(v: Boolean) = viewModelScope.launch { container.settingsRepository.setShowDotsDuringRecording(v) }
    fun setShowGrid(v: Boolean) = viewModelScope.launch { container.settingsRepository.setShowGridInEditor(v) }
    fun setShowCrosshair(v: Boolean) = viewModelScope.launch { container.settingsRepository.setShowCenterCrosshair(v) }
    fun setSnapToGrid(v: Boolean) = viewModelScope.launch { container.settingsRepository.setSnapToGrid(v) }
    fun setHaptics(v: Boolean) = viewModelScope.launch { container.settingsRepository.setHapticsEnabled(v) }
    fun setBgDim(v: Float) = viewModelScope.launch { container.settingsRepository.setBgDimOpacity(v) }

    fun setMasterSpawnSpeedMs(ms: Int) = viewModelScope.launch { container.settingsRepository.setMasterSpawnSpeedMs(ms) }
    fun setMasterActiveTimeMs(ms: Int) = viewModelScope.launch { container.settingsRepository.setMasterActiveTimeMs(ms) }
    fun setMasterSlowStart(enabled: Boolean) = viewModelScope.launch { container.settingsRepository.setMasterSlowStartEnabled(enabled) }
    fun addCustomSpawnPreset(ms: Int) = viewModelScope.launch { container.settingsRepository.addCustomSpawnPreset(ms) }
    fun removeCustomSpawnPreset(ms: Int) = viewModelScope.launch { container.settingsRepository.removeCustomSpawnPreset(ms) }
    fun addCustomActivePreset(ms: Int) = viewModelScope.launch { container.settingsRepository.addCustomActivePreset(ms) }
    fun removeCustomActivePreset(ms: Int) = viewModelScope.launch { container.settingsRepository.removeCustomActivePreset(ms) }

    fun saveMasterDrillSession(
        layout: LayoutModel,
        clicks: List<RecordedClick>,
        durationMs: Long,
        screenWidthPx: Int,
        screenHeightPx: Int,
        onSaved: (AnalysisSessionModel) -> Unit
    ) {
        if (clicks.isEmpty()) return
        viewModelScope.launch {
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
            val stats = AnalysisEngine.analyze(layout.controls, clicks, aspect)
            val session = AnalysisSessionModel(
                id = UUID.randomUUID().toString(),
                layoutId = layout.id,
                layoutName = layout.name,
                sessionName = "${layout.name} Master Drill",
                createdAt = System.currentTimeMillis(),
                durationMs = durationMs,
                totalClicks = clicks.size,
                screenWidthPx = w,
                screenHeightPx = h,
                layoutSnapshot = snapshot,
                clicks = clicks,
                buttonStats = stats
            )
            container.repository.saveSession(session)
            onSaved(session)
        }
    }

    fun saveSmartAdjustedLayout(
        newLayout: LayoutModel,
        sourceLayout: LayoutModel,
        currentClicks: List<RecordedClick>,
        durationMs: Long,
        screenWidthPx: Int,
        screenHeightPx: Int,
        onSaved: (LayoutModel) -> Unit
    ) {
        viewModelScope.launch {
            if (currentClicks.isNotEmpty()) {
                val w = if (screenWidthPx > 0) screenWidthPx else sourceLayout.screenWidthPx
                val h = if (screenHeightPx > 0) screenHeightPx else sourceLayout.screenHeightPx
                val aspect = AnalysisEngine.safeAspectRatio(w, h)
                val snapshot = LayoutSnapshot(
                    layoutId = sourceLayout.id,
                    layoutName = sourceLayout.name,
                    screenWidthPx = w,
                    screenHeightPx = h,
                    orientation = "LANDSCAPE",
                    controls = sourceLayout.controls,
                    backgroundImagePath = sourceLayout.backgroundImagePath,
                    bgFillBounds = sourceLayout.bgFillBounds
                )
                val stats = AnalysisEngine.analyze(sourceLayout.controls, currentClicks, aspect)
                container.repository.saveSession(
                    AnalysisSessionModel(
                        id = UUID.randomUUID().toString(),
                        layoutId = sourceLayout.id,
                        layoutName = sourceLayout.name,
                        sessionName = "${sourceLayout.name} Master Drill (Smart Adjust)",
                        createdAt = System.currentTimeMillis(),
                        durationMs = durationMs,
                        totalClicks = currentClicks.size,
                        screenWidthPx = w,
                        screenHeightPx = h,
                        layoutSnapshot = snapshot,
                        clicks = currentClicks,
                        buttonStats = stats
                    )
                )
            }
            val baseName = newLayout.name.trim().ifEmpty { "${sourceLayout.name} Smart" }
            val existingNames = layouts.value.map { it.name.trim().lowercase() }.toSet()
            var finalName = baseName
            var counter = 2
            while (finalName.lowercase() in existingNames && counter < 100) {
                finalName = "$baseName $counter"
                counter++
            }
            val savedLayout = newLayout.copy(name = finalName)
            container.repository.saveLayout(savedLayout)
            container.settingsRepository.setActiveLayoutId(savedLayout.id)
            container.recordingManager.selectLayoutIfIdle(savedLayout)
            onSaved(savedLayout)
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(container) as T
        }
    }
}
