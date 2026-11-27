package com.example.tikiscanner.ui.state

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tikiscanner.data.local.ScanSessionEntity
import com.example.tikiscanner.data.local.SignalMeasurementEntity
import com.example.tikiscanner.data.local.SpeedTestResultEntity
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.PermissionSummary
import com.example.tikiscanner.data.model.SpeedTestPhase
import com.example.tikiscanner.data.model.SpeedTestState
import com.example.tikiscanner.data.preferences.UserPreferences
import com.example.tikiscanner.data.repository.SignalRepository
import com.example.tikiscanner.ui.theme.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: SignalRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = repository.userPreferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val _permissions = MutableStateFlow(repository.currentPermissions())
    val permissions: StateFlow<PermissionSummary> = _permissions.asStateFlow()

    val telemetry: StateFlow<LiveTelemetryState> = repository.observeTelemetry(
        intervalMs = { preferences.value.scanIntervalMs },
        autoScan = { preferences.value.autoTriggerWifiScan }
    )
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), LiveTelemetryState())

    // Collected strictly by ScannerScreen so IMU updates never trigger global recompositions
    val orientation: StateFlow<Triple<Float, Float, Float>> = repository.observeOrientation()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(1_000L), Triple(0f, 0f, 0f))

    val sessions: StateFlow<List<ScanSessionEntity>> = repository.sessions
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val allMeasurements: StateFlow<List<SignalMeasurementEntity>> = repository.allMeasurements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val recentMeasurements: StateFlow<List<SignalMeasurementEntity>> = repository.recentMeasurements
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    val speedTestHistory: StateFlow<List<SpeedTestResultEntity>> = repository.speedTestHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private val _selectedSessionId = MutableStateFlow<Long?>(null)
    val selectedSessionId: StateFlow<Long?> = _selectedSessionId.asStateFlow()

    private val _speedTestState = MutableStateFlow(SpeedTestState())
    val speedTestState: StateFlow<SpeedTestState> = _speedTestState.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var speedTestJob: Job? = null

    fun refreshPermissions() {
        _permissions.value = repository.currentPermissions()
    }

    fun selectSession(sessionId: Long?) {
        _selectedSessionId.value = sessionId
    }

    fun createSession(name: String, environmentType: String) {
        viewModelScope.launch {
            val id = repository.createSession(name, environmentType)
            _selectedSessionId.value = id
            _events.tryEmit("Session \"$name\" created")
        }
    }

    fun saveScanPoint(
        locationLabel: String,
        mapX: Float? = null,
        mapY: Float? = null,
        isManualPlacement: Boolean = false,
        notes: String = ""
    ) {
        viewModelScope.launch {
            val current = telemetry.value
            val defaultEnv = preferences.value.defaultFloorLayout
            val sessionId = _selectedSessionId.value ?: repository.ensureActiveSession(defaultEnv)
            if (_selectedSessionId.value == null) {
                _selectedSessionId.value = sessionId
            }
            repository.saveMeasurement(
                telemetry = current,
                sessionId = sessionId,
                defaultEnv = defaultEnv,
                locationLabel = locationLabel,
                mapX = mapX,
                mapY = mapY,
                isManualPlacement = isManualPlacement,
                notes = notes
            )
            val dbmText = current.primaryDbm?.let { "$it dBm" } ?: "Offline"
            _events.tryEmit("Saved $locationLabel ($dbmText)")
        }
    }

    fun assignMeasurementCoordinates(id: Long, mapX: Float, mapY: Float) {
        viewModelScope.launch {
            repository.assignMeasurementCoordinates(id, mapX, mapY)
            _events.tryEmit("Scan point mapped to floor plan")
        }
    }

    fun deleteMeasurement(id: Long) {
        viewModelScope.launch {
            repository.deleteMeasurement(id)
            _events.tryEmit("Measurement deleted")
        }
    }

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            if (_selectedSessionId.value == id) _selectedSessionId.value = null
            repository.deleteSession(id)
            _events.tryEmit("Session deleted")
        }
    }

    fun clearAllRecords() {
        viewModelScope.launch {
            _selectedSessionId.value = null
            repository.clearAllRecords()
            _events.tryEmit("All saved telemetry cleared")
        }
    }

    fun startSpeedTest() {
        if (speedTestJob?.isActive == true) return
        val snapshotTelemetry = telemetry.value
        speedTestJob = viewModelScope.launch {
            repository.runSpeedTest().collect { state ->
                _speedTestState.value = state
                if (state.phase == SpeedTestPhase.COMPLETED &&
                    state.downloadMbps != null &&
                    state.uploadMbps != null &&
                    state.pingMs != null
                ) {
                    repository.saveSpeedTestResult(
                        downloadMbps = state.downloadMbps,
                        uploadMbps = state.uploadMbps,
                        pingMs = state.pingMs,
                        jitterMs = state.jitterMs ?: 0,
                        telemetry = snapshotTelemetry,
                        serverLabel = state.serverLabel
                    )
                    _events.tryEmit("Speed test saved to history")
                }
            }
        }
    }

    fun cancelSpeedTest() {
        speedTestJob?.cancel()
        speedTestJob = null
        _speedTestState.value = SpeedTestState()
    }

    fun setOperatorAlias(alias: String) = viewModelScope.launch { repository.setOperatorAlias(alias) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { repository.setThemeMode(mode) }
    fun setScanIntervalMs(ms: Long) = viewModelScope.launch { repository.setScanIntervalMs(ms) }
    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch { repository.setReducedMotion(enabled) }
    fun setCameraReticleGrid(enabled: Boolean) = viewModelScope.launch { repository.setCameraReticleGrid(enabled) }
    fun setPreferBackCamera(preferBack: Boolean) = viewModelScope.launch { repository.setPreferBackCamera(preferBack) }
    fun setAutoTriggerWifiScan(enabled: Boolean) = viewModelScope.launch { repository.setAutoTriggerWifiScan(enabled) }
    fun setDefaultFloorLayout(layout: String) = viewModelScope.launch { repository.setDefaultFloorLayout(layout) }

    class Factory(private val repository: SignalRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repository) as T
        }
    }
}
