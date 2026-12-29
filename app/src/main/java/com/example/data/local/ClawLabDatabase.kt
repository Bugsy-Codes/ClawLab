package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [LayoutEntity::class, AnalysisSessionEntity::class],
    version = 2,
    exportSchema = false
)
abstract class ClawLabDatabase : RoomDatabase() {
    abstract fun layoutDao(): LayoutDao
    abstract fun analysisSessionDao(): AnalysisSessionDao

    companion object {
        @Volatile
        private var INSTANCE: ClawLabDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE layouts ADD COLUMN backgroundImagePath TEXT")
                db.execSQL("ALTER TABLE layouts ADD COLUMN bgFillBounds INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getInstance(context: Context): ClawLabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ClawLabDatabase::class.java,
                    "clawlab_database.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
