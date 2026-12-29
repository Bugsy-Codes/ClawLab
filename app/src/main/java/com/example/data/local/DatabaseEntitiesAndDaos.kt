package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "layouts")
data class LayoutEntity(
    @PrimaryKey val id: String,
    val name: String,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val orientation: String,
    val controlsJson: String,
    val createdAt: Long,
    val updatedAt: Long,
    val backgroundImagePath: String? = null,
    val bgFillBounds: Boolean = true
)

@Entity(tableName = "analysis_sessions")
data class AnalysisSessionEntity(
    @PrimaryKey val id: String,
    val layoutId: String,
    val layoutName: String,
    val sessionName: String,
    val createdAt: Long,
    val durationMs: Long,
    val totalClicks: Int,
    val screenWidthPx: Int,
    val screenHeightPx: Int,
    val layoutSnapshotJson: String,
    val clicksJson: String,
    val buttonStatsJson: String
)

@Dao
interface LayoutDao {
    @Query("SELECT * FROM layouts ORDER BY updatedAt DESC")
    fun observeAllLayouts(): Flow<List<LayoutEntity>>

    @Query("SELECT * FROM layouts WHERE id = :id LIMIT 1")
    suspend fun getLayoutById(id: String): LayoutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLayout(layout: LayoutEntity)

    @Query("DELETE FROM layouts WHERE id = :id")
    suspend fun deleteLayoutById(id: String)
}

@Dao
interface AnalysisSessionDao {
    @Query("SELECT * FROM analysis_sessions ORDER BY createdAt DESC")
    fun observeAllSessions(): Flow<List<AnalysisSessionEntity>>

    @Query("SELECT * FROM analysis_sessions WHERE layoutId = :layoutId ORDER BY createdAt DESC")
    fun observeSessionsForLayout(layoutId: String): Flow<List<AnalysisSessionEntity>>

    @Query("SELECT * FROM analysis_sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: String): AnalysisSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: AnalysisSessionEntity)

    @Query("DELETE FROM analysis_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: String)
}
