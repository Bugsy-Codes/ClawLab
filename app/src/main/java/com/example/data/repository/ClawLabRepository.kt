package com.example.data.repository

import com.example.data.local.AnalysisSessionDao
import com.example.data.local.AnalysisSessionEntity
import com.example.data.local.LayoutDao
import com.example.data.local.LayoutEntity
import com.example.data.model.AnalysisSessionModel
import com.example.data.model.ButtonAnalysisResult
import com.example.data.model.ControlElement
import com.example.data.model.LayoutModel
import com.example.data.model.LayoutSnapshot
import com.example.data.model.RecordedClick
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class ClawLabRepository(
    private val layoutDao: LayoutDao,
    private val sessionDao: AnalysisSessionDao
) {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val controlsAdapter = moshi.adapter<List<ControlElement>>(
        Types.newParameterizedType(List::class.java, ControlElement::class.java)
    )
    private val clicksAdapter = moshi.adapter<List<RecordedClick>>(
        Types.newParameterizedType(List::class.java, RecordedClick::class.java)
    )
    private val statsAdapter = moshi.adapter<List<ButtonAnalysisResult>>(
        Types.newParameterizedType(List::class.java, ButtonAnalysisResult::class.java)
    )
    private val snapshotAdapter = moshi.adapter(LayoutSnapshot::class.java)

    val allLayouts: Flow<List<LayoutModel>> = layoutDao.observeAllLayouts().map { list ->
        list.map { it.toModel() }
    }

    val allSessions: Flow<List<AnalysisSessionModel>> = sessionDao.observeAllSessions().map { list ->
        list.mapNotNull { it.toModelOrNull() }
    }

    fun observeSessionsForLayout(layoutId: String): Flow<List<AnalysisSessionModel>> =
        sessionDao.observeSessionsForLayout(layoutId).map { list ->
            list.mapNotNull { it.toModelOrNull() }
        }

    suspend fun getLayoutById(id: String): LayoutModel? = withContext(Dispatchers.IO) {
        layoutDao.getLayoutById(id)?.toModel()
    }

    suspend fun saveLayout(layout: LayoutModel) = withContext(Dispatchers.IO) {
        layoutDao.upsertLayout(
            LayoutEntity(
                id = layout.id,
                name = layout.name.trim(),
                screenWidthPx = layout.screenWidthPx,
                screenHeightPx = layout.screenHeightPx,
                orientation = layout.orientation,
                controlsJson = controlsAdapter.toJson(layout.controls),
                createdAt = layout.createdAt,
                updatedAt = System.currentTimeMillis(),
                backgroundImagePath = layout.backgroundImagePath,
                bgFillBounds = layout.bgFillBounds
            )
        )
    }

    suspend fun deleteLayout(id: String) = withContext(Dispatchers.IO) {
        layoutDao.deleteLayoutById(id)
    }

    suspend fun getSessionById(id: String): AnalysisSessionModel? = withContext(Dispatchers.IO) {
        sessionDao.getSessionById(id)?.toModelOrNull()
    }

    suspend fun saveSession(session: AnalysisSessionModel) = withContext(Dispatchers.IO) {
        sessionDao.upsertSession(
            AnalysisSessionEntity(
                id = session.id,
                layoutId = session.layoutId,
                layoutName = session.layoutName,
                sessionName = session.sessionName.trim(),
                createdAt = session.createdAt,
                durationMs = session.durationMs,
                totalClicks = session.totalClicks,
                screenWidthPx = session.screenWidthPx,
                screenHeightPx = session.screenHeightPx,
                layoutSnapshotJson = snapshotAdapter.toJson(session.layoutSnapshot),
                clicksJson = clicksAdapter.toJson(session.clicks),
                buttonStatsJson = statsAdapter.toJson(session.buttonStats)
            )
        )
    }

    suspend fun deleteSession(id: String) = withContext(Dispatchers.IO) {
        sessionDao.deleteSessionById(id)
    }

    private fun LayoutEntity.toModel(): LayoutModel {
        val parsed = runCatching { controlsAdapter.fromJson(controlsJson) }.getOrNull().orEmpty()
        return LayoutModel(
            id = id,
            name = name,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            orientation = orientation,
            controls = parsed,
            createdAt = createdAt,
            updatedAt = updatedAt,
            backgroundImagePath = backgroundImagePath,
            bgFillBounds = bgFillBounds
        )
    }

    private fun AnalysisSessionEntity.toModelOrNull(): AnalysisSessionModel? {
        val snapshot = runCatching { snapshotAdapter.fromJson(layoutSnapshotJson) }.getOrNull() ?: return null
        val clicks = runCatching { clicksAdapter.fromJson(clicksJson) }.getOrNull().orEmpty()
        val stats = runCatching { statsAdapter.fromJson(buttonStatsJson) }.getOrNull().orEmpty()
        return AnalysisSessionModel(
            id = id,
            layoutId = layoutId,
            layoutName = layoutName,
            sessionName = sessionName,
            createdAt = createdAt,
            durationMs = durationMs,
            totalClicks = totalClicks,
            screenWidthPx = screenWidthPx,
            screenHeightPx = screenHeightPx,
            layoutSnapshot = snapshot,
            clicks = clicks,
            buttonStats = stats
        )
    }
}
