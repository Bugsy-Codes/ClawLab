package com.example

import android.app.Application
import com.example.data.local.ClawLabDatabase
import com.example.data.preferences.SettingsRepository
import com.example.data.recording.RecordingSessionManager
import com.example.data.repository.ClawLabRepository
import com.example.shizuku.ShizukuTouchManager

class AppContainer(application: Application) {
    private val database: ClawLabDatabase by lazy {
        ClawLabDatabase.getInstance(application)
    }
    val repository: ClawLabRepository by lazy {
        ClawLabRepository(database.layoutDao(), database.analysisSessionDao())
    }
    val settingsRepository: SettingsRepository by lazy {
        SettingsRepository(application)
    }
    val recordingManager: RecordingSessionManager by lazy {
        RecordingSessionManager(repository)
    }
    val shizukuManager: ShizukuTouchManager by lazy {
        ShizukuTouchManager(application, recordingManager)
    }
}

class ClawLabApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
