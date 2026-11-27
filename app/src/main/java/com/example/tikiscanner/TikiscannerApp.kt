package com.example.tikiscanner

import android.app.Application
import com.example.tikiscanner.data.local.TikiscannerDatabase
import com.example.tikiscanner.data.preferences.UserPreferencesRepository
import com.example.tikiscanner.data.repository.SignalRepository
import com.example.tikiscanner.data.source.SignalTelemetryMonitor
import com.example.tikiscanner.data.source.SpeedTestEngine

class TikiscannerApp : Application() {
    lateinit var repository: SignalRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val database = TikiscannerDatabase.getInstance(this)
        val telemetryMonitor = SignalTelemetryMonitor(this)
        val speedTestEngine = SpeedTestEngine(this)
        val prefsRepository = UserPreferencesRepository(this)
        repository = SignalRepository(
            telemetryMonitor = telemetryMonitor,
            speedTestEngine = speedTestEngine,
            sessionDao = database.sessionDao(),
            measurementDao = database.measurementDao(),
            speedTestDao = database.speedTestDao(),
            preferencesRepository = prefsRepository
        )
    }
}
