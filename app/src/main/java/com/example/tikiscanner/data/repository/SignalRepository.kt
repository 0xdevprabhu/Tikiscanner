package com.example.tikiscanner.data.repository

import com.example.tikiscanner.data.local.MeasurementDao
import com.example.tikiscanner.data.local.ScanSessionEntity
import com.example.tikiscanner.data.local.SessionDao
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.local.SpeedTestDao
import com.example.tikiscanner.data.local.SpeedTestResultEntity
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.NetworkTransport
import com.example.tikiscanner.data.model.PermissionSummary
import com.example.tikiscanner.data.model.SpeedTestState
import com.example.tikiscanner.data.preferences.UserPreferences
import com.example.tikiscanner.data.preferences.UserPreferencesRepository
import com.example.tikiscanner.data.source.SignalTelemetryMonitor
import com.example.tikiscanner.data.source.SpeedTestEngine
import com.example.tikiscanner.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow

class SignalRepository(
    private val telemetryMonitor: SignalTelemetryMonitor,
    private val speedTestEngine: SpeedTestEngine,
    private val sessionDao: SessionDao,
    private val measurementDao: MeasurementDao,
    private val speedTestDao: SpeedTestDao,
    private val preferencesRepository: UserPreferencesRepository
) {
    val userPreferences: Flow<UserPreferences> = preferencesRepository.preferences
    val sessions: Flow<List<ScanSessionEntity>> = sessionDao.observeAllSessions()
    val allMeasurements: Flow<List<SignalMeasurementEntity>> = measurementDao.observeAllMeasurements()
    val recentMeasurements: Flow<List<SignalMeasurementEntity>> = measurementDao.observeRecentMeasurements(6)
    val speedTestHistory: Flow<List<SpeedTestResultEntity>> = speedTestDao.observeAllResults()

    fun currentPermissions(): PermissionSummary = telemetryMonitor.currentPermissions()

    fun observeTelemetry(intervalMs: () -> Long, autoScan: () -> Boolean): Flow<LiveTelemetryState> =
        telemetryMonitor.observeTelemetry(intervalMs, autoScan)

    fun observeOrientation(): Flow<Triple<Float, Float, Float>> =
        telemetryMonitor.observeOrientation()

    fun runSpeedTest(): Flow<SpeedTestState> = speedTestEngine.runSpeedTest()

    suspend fun ensureActiveSession(defaultEnv: String): Long {
        val existing = sessionDao.getLatestSession()
        if (existing != null) return existing.id
        return sessionDao.insertSession(
            ScanSessionEntity(
                name = "$defaultEnv Survey",
                environmentType = defaultEnv
            )
        )
    }

    suspend fun createSession(name: String, environmentType: String, notes: String = ""): Long {
        return sessionDao.insertSession(
            ScanSessionEntity(
                name = name.ifBlank { "Signal Survey" },
                environmentType = environmentType,
                notes = notes
            )
        )
    }

    suspend fun saveMeasurement(
        telemetry: LiveTelemetryState,
        sessionId: Long?,
        defaultEnv: String,
        locationLabel: String,
        mapX: Float? = null,
        mapY: Float? = null,
        isManualPlacement: Boolean = false,
        notes: String = ""
    ): Long {
        val targetSessionId = sessionId ?: ensureActiveSession(defaultEnv)
        val subtype = when (telemetry.activeTransport) {
            NetworkTransport.WIFI -> telemetry.wifi.wifiStandard
            NetworkTransport.CELLULAR -> telemetry.cellular.networkType
            NetworkTransport.NONE -> "Offline"
        }
        val freq = if (telemetry.activeTransport == NetworkTransport.WIFI) telemetry.wifi.frequencyMhz else null
        val speed = if (telemetry.activeTransport == NetworkTransport.WIFI) telemetry.wifi.linkSpeedMbps else null

        return measurementDao.insertMeasurement(
            SignalMeasurementEntity(
                sessionId = targetSessionId,
                transportType = telemetry.activeTransport.name,
                dbm = telemetry.primaryDbm,
                qualityPercent = telemetry.primaryQualityPercent,
                networkName = telemetry.primarySourceLabel,
                networkSubtype = subtype,
                frequencyMhz = freq,
                linkSpeedMbps = speed,
                locationLabel = locationLabel.ifBlank { "Scan Point" },
                mapX = mapX,
                mapY = mapY,
                isManualPlacement = isManualPlacement,
                notes = notes
            )
        )
    }

    suspend fun saveSpeedTestResult(
        downloadMbps: Float,
        uploadMbps: Float,
        pingMs: Int,
        jitterMs: Int,
        telemetry: LiveTelemetryState,
        serverLabel: String
    ): Long {
        return speedTestDao.insertResult(
            SpeedTestResultEntity(
                downloadMbps = downloadMbps,
                uploadMbps = uploadMbps,
                pingMs = pingMs,
                jitterMs = jitterMs,
                transportType = telemetry.activeTransport.name,
                networkName = telemetry.primarySourceLabel,
                serverLabel = serverLabel
            )
        )
    }

    suspend fun assignMeasurementCoordinates(id: Long, mapX: Float, mapY: Float) =
        measurementDao.updateCoordinates(id, mapX, mapY)

    suspend fun deleteMeasurement(id: Long) = measurementDao.deleteMeasurement(id)
    suspend fun deleteSession(id: Long) = sessionDao.deleteSession(id)
    suspend fun clearAllRecords() {
        measurementDao.deleteAllMeasurements()
        sessionDao.deleteAllSessions()
        speedTestDao.deleteAllResults()
    }

    suspend fun setOperatorAlias(alias: String) = preferencesRepository.setOperatorAlias(alias)
    suspend fun setThemeMode(mode: ThemeMode) = preferencesRepository.setThemeMode(mode)
    suspend fun setScanIntervalMs(ms: Long) = preferencesRepository.setScanIntervalMs(ms)
    suspend fun setReducedMotion(enabled: Boolean) = preferencesRepository.setReducedMotion(enabled)
    suspend fun setCameraReticleGrid(enabled: Boolean) = preferencesRepository.setCameraReticleGrid(enabled)
    suspend fun setPreferBackCamera(preferBack: Boolean) = preferencesRepository.setPreferBackCamera(preferBack)
    suspend fun setAutoTriggerWifiScan(enabled: Boolean) = preferencesRepository.setAutoTriggerWifiScan(enabled)
    suspend fun setDefaultFloorLayout(layout: String) = preferencesRepository.setDefaultFloorLayout(layout)
}
