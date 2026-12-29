package com.example.data.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "clawlab_settings")

data class AppSettings(
    val dotSizeDp: Float = 8f,
    val showDotsDuringRecording: Boolean = true,
    val showGridInEditor: Boolean = true,
    val showCenterCrosshair: Boolean = true,
    val snapToGrid: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val bgDimOpacity: Float = 0.35f,
    val activeLayoutId: String? = null,
    // Master Control reflex drill settings
    val masterSpawnSpeedMs: Int = 900,
    val masterActiveTimeMs: Int = 800,
    val masterSlowStartEnabled: Boolean = true,
    val masterCustomSpawnPresets: List<Int> = emptyList(),
    val masterCustomActivePresets: List<Int> = emptyList()
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val DOT_SIZE_DP = floatPreferencesKey("dot_size_dp")
        val SHOW_DOTS_LIVE = booleanPreferencesKey("show_dots_live")
        val SHOW_GRID = booleanPreferencesKey("show_grid")
        val SHOW_CROSSHAIR = booleanPreferencesKey("show_crosshair")
        val SNAP_TO_GRID = booleanPreferencesKey("snap_to_grid")
        val HAPTICS = booleanPreferencesKey("haptics")
        val BG_DIM = floatPreferencesKey("bg_dim")
        val ACTIVE_LAYOUT_ID = stringPreferencesKey("active_layout_id")

        val MASTER_SPAWN_MS = intPreferencesKey("master_spawn_ms")
        val MASTER_ACTIVE_MS = intPreferencesKey("master_active_ms")
        val MASTER_SLOW_START = booleanPreferencesKey("master_slow_start")
        val MASTER_CUSTOM_SPAWN_PRESETS = stringPreferencesKey("master_custom_spawn_presets")
        val MASTER_CUSTOM_ACTIVE_PRESETS = stringPreferencesKey("master_custom_active_presets")
    }

    companion object {
        val DEFAULT_SPAWN_PRESETS = listOf(400, 600, 900, 1200, 1600)
        val DEFAULT_ACTIVE_PRESETS = listOf(350, 550, 800, 1100, 1500)
        const val MIN_CUSTOM_MS = 100
        const val MAX_CUSTOM_MS = 5000
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            dotSizeDp = (prefs[Keys.DOT_SIZE_DP] ?: 8f).coerceIn(4f, 16f),
            showDotsDuringRecording = prefs[Keys.SHOW_DOTS_LIVE] ?: true,
            showGridInEditor = prefs[Keys.SHOW_GRID] ?: true,
            showCenterCrosshair = prefs[Keys.SHOW_CROSSHAIR] ?: true,
            snapToGrid = prefs[Keys.SNAP_TO_GRID] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS] ?: true,
            bgDimOpacity = (prefs[Keys.BG_DIM] ?: 0.35f).coerceIn(0f, 0.75f),
            activeLayoutId = prefs[Keys.ACTIVE_LAYOUT_ID],
            masterSpawnSpeedMs = (prefs[Keys.MASTER_SPAWN_MS] ?: 900).coerceIn(MIN_CUSTOM_MS, MAX_CUSTOM_MS),
            masterActiveTimeMs = (prefs[Keys.MASTER_ACTIVE_MS] ?: 800).coerceIn(MIN_CUSTOM_MS, MAX_CUSTOM_MS),
            masterSlowStartEnabled = prefs[Keys.MASTER_SLOW_START] ?: true,
            masterCustomSpawnPresets = parsePresetList(prefs[Keys.MASTER_CUSTOM_SPAWN_PRESETS]),
            masterCustomActivePresets = parsePresetList(prefs[Keys.MASTER_CUSTOM_ACTIVE_PRESETS])
        )
    }

    private fun parsePresetList(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in MIN_CUSTOM_MS..MAX_CUSTOM_MS }
            .distinct()
            .sorted()
    }

    suspend fun setDotSizeDp(size: Float) {
        context.dataStore.edit { it[Keys.DOT_SIZE_DP] = size.coerceIn(4f, 16f) }
    }

    suspend fun setShowDotsDuringRecording(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_DOTS_LIVE] = enabled }
    }

    suspend fun setShowGridInEditor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_GRID] = enabled }
    }

    suspend fun setShowCenterCrosshair(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_CROSSHAIR] = enabled }
    }

    suspend fun setSnapToGrid(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SNAP_TO_GRID] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS] = enabled }
    }

    suspend fun setBgDimOpacity(opacity: Float) {
        context.dataStore.edit { it[Keys.BG_DIM] = opacity.coerceIn(0f, 0.75f) }
    }

    suspend fun setActiveLayoutId(id: String?) {
        context.dataStore.edit {
            if (id == null) it.remove(Keys.ACTIVE_LAYOUT_ID) else it[Keys.ACTIVE_LAYOUT_ID] = id
        }
    }

    suspend fun setMasterSpawnSpeedMs(ms: Int) {
        context.dataStore.edit { it[Keys.MASTER_SPAWN_MS] = ms.coerceIn(MIN_CUSTOM_MS, MAX_CUSTOM_MS) }
    }

    suspend fun setMasterActiveTimeMs(ms: Int) {
        context.dataStore.edit { it[Keys.MASTER_ACTIVE_MS] = ms.coerceIn(MIN_CUSTOM_MS, MAX_CUSTOM_MS) }
    }

    suspend fun setMasterSlowStartEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MASTER_SLOW_START] = enabled }
    }

    suspend fun addCustomSpawnPreset(ms: Int) {
        val clamped = ms.coerceIn(MIN_CUSTOM_MS, MAX_CUSTOM_MS)
        context.dataStore.edit { prefs ->
            val current = parsePresetList(prefs[Keys.MASTER_CUSTOM_SPAWN_PRESETS]).toMutableSet()
            if (clamped !in DEFAULT_SPAWN_PRESETS) current.add(clamped)
            prefs[Keys.MASTER_CUSTOM_SPAWN_PRESETS] = current.sorted().joinToString(",")
            prefs[Keys.MASTER_SPAWN_MS] = clamped
        }
    }

    suspend fun removeCustomSpawnPreset(ms: Int) {
        context.dataStore.edit { prefs ->
            val updated = parsePresetList(prefs[Keys.MASTER_CUSTOM_SPAWN_PRESETS]).filterNot { it == ms }
            prefs[Keys.MASTER_CUSTOM_SPAWN_PRESETS] = updated.joinToString(",")
        }
    }

    suspend fun addCustomActivePreset(ms: Int) {
        val clamped = ms.coerceIn(MIN_CUSTOM_MS, MAX_CUSTOM_MS)
        context.dataStore.edit { prefs ->
            val current = parsePresetList(prefs[Keys.MASTER_CUSTOM_ACTIVE_PRESETS]).toMutableSet()
            if (clamped !in DEFAULT_ACTIVE_PRESETS) current.add(clamped)
            prefs[Keys.MASTER_CUSTOM_ACTIVE_PRESETS] = current.sorted().joinToString(",")
            prefs[Keys.MASTER_ACTIVE_MS] = clamped
        }
    }

    suspend fun removeCustomActivePreset(ms: Int) {
        context.dataStore.edit { prefs ->
            val updated = parsePresetList(prefs[Keys.MASTER_CUSTOM_ACTIVE_PRESETS]).filterNot { it == ms }
            prefs[Keys.MASTER_CUSTOM_ACTIVE_PRESETS] = updated.joinToString(",")
        }
    }
}
