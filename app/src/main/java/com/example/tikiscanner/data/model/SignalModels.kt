package com.example.tikiscanner.data.model

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import com.example.tikiscanner.ui.theme.LightTikiPalette
import com.example.tikiscanner.ui.theme.LocalTikiColors

enum class SignalQualityTier(val label: String) {
    EXCELLENT("EXCELLENT"),
    GOOD("GOOD"),
    FAIR("FAIR"),
    WEAK("WEAK"),
    OFFLINE("OFFLINE");

    val color: Color
        get() = when (this) {
            EXCELLENT, GOOD -> LightTikiPalette.signalStrong
            FAIR -> LightTikiPalette.signalMedium
            WEAK -> LightTikiPalette.signalWeak
            OFFLINE -> LightTikiPalette.textMuted
        }

    @Composable
    @ReadOnlyComposable
    fun themedColor(): Color {
        val c = LocalTikiColors.current
        return when (this) {
            EXCELLENT, GOOD -> c.signalStrong
            FAIR -> c.signalMedium
            WEAK -> c.signalWeak
            OFFLINE -> c.textMuted
        }
    }
}

enum class NetworkTransport {
    WIFI,
    CELLULAR,
    NONE
}

data class WifiNeighbor(
    val ssid: String,
    val bssid: String,
    val rssiDbm: Int,
    val frequencyMhz: Int,
    val channel: Int,
    val bandLabel: String,
    val security: String
)

data class WifiTelemetry(
    val isEnabled: Boolean = false,
    val isConnected: Boolean = false,
    val ssid: String? = null,
    val bssid: String? = null,
    val rssiDbm: Int? = null,
    val qualityPercent: Int = 0,
    val frequencyMhz: Int? = null,
    val channel: Int? = null,
    val bandLabel: String = "--",
    val linkSpeedMbps: Int? = null,
    val rxLinkSpeedMbps: Int? = null,
    val txLinkSpeedMbps: Int? = null,
    val wifiStandard: String = "Standard",
    val ipAddress: String? = null,
    val gateway: String? = null,
    val dnsServer: String? = null,
    val isLocationRequiredForSsid: Boolean = false,
    val neighbors: List<WifiNeighbor> = emptyList()
)

data class CellularTelemetry(
    val isAvailable: Boolean = false,
    val isActiveData: Boolean = false,
    val networkType: String = "Unavailable",
    val operatorName: String? = null,
    val simOperatorName: String? = null,
    val simCountryIso: String? = null,
    val simStateLabel: String = "Unknown",
    val dbm: Int? = null,
    val asuLevel: Int? = null,
    val signalBars: Int = 0,
    val qualityPercent: Int = 0,
    val rsrpDbm: Int? = null,
    val rsrqDb: Int? = null,
    val rssnrDb: Int? = null,
    val pci: Int? = null,
    val tacOrLac: Int? = null,
    val isRoaming: Boolean = false,
    val isPermissionMissing: Boolean = false
)

data class LiveTelemetryState(
    val activeTransport: NetworkTransport = NetworkTransport.NONE,
    val primaryDbm: Int? = null,
    val primaryQualityPercent: Int = 0,
    val primaryTier: SignalQualityTier = SignalQualityTier.OFFLINE,
    val primarySourceLabel: String = "No Active Connection",
    val wifi: WifiTelemetry = WifiTelemetry(),
    val cellular: CellularTelemetry = CellularTelemetry(),
    val rssiHistory: List<Int> = emptyList(),
    val cellularHistory: List<Int> = emptyList(),
    val devicePitchDeg: Float = 0f,
    val deviceRollDeg: Float = 0f,
    val deviceAzimuthDeg: Float = 0f,
    val arCoreStatus: String = "Checking...",
    val arCoreSupported: Boolean = false,
    val lastUpdatedMillis: Long = 0L
)

enum class SpeedTestPhase {
    IDLE,
    PING,
    DOWNLOAD,
    UPLOAD,
    COMPLETED,
    ERROR
}

data class SpeedTestState(
    val phase: SpeedTestPhase = SpeedTestPhase.IDLE,
    val progress: Float = 0f,
    val currentMbps: Float = 0f,
    val downloadMbps: Float? = null,
    val uploadMbps: Float? = null,
    val pingMs: Int? = null,
    val jitterMs: Int? = null,
    val serverLabel: String = "Cloudflare Edge",
    val errorMessage: String? = null,
    val samplesMbps: List<Float> = emptyList()
)

data class PermissionSummary(
    val cameraGranted: Boolean = false,
    val locationGranted: Boolean = false,
    val nearbyWifiGranted: Boolean = false,
    val phoneStateGranted: Boolean = false
) {
    val canReadWifiSsid: Boolean get() = locationGranted || nearbyWifiGranted
    val canReadCellInfo: Boolean get() = locationGranted
}

object SignalMath {
    fun rssiToQualityPercent(dbm: Int?): Int {
        if (dbm == null || dbm <= -120) return 0
        // Maps -100 dBm -> 0%, -45 dBm -> 100%
        return (((dbm + 100f) / 55f) * 100f).toInt().coerceIn(0, 100)
    }

    fun cellularDbmToQualityPercent(dbm: Int?): Int {
        if (dbm == null || dbm <= -140) return 0
        // Maps -125 dBm -> 0%, -70 dBm -> 100%
        return (((dbm + 125f) / 55f) * 100f).toInt().coerceIn(0, 100)
    }

    fun tierForDbm(dbm: Int?, isCellular: Boolean = false): SignalQualityTier {
        if (dbm == null) return SignalQualityTier.OFFLINE
        return if (!isCellular) {
            when {
                dbm >= -55 -> SignalQualityTier.EXCELLENT
                dbm >= -67 -> SignalQualityTier.GOOD
                dbm >= -78 -> SignalQualityTier.FAIR
                else -> SignalQualityTier.WEAK
            }
        } else {
            when {
                dbm >= -85 -> SignalQualityTier.EXCELLENT
                dbm >= -98 -> SignalQualityTier.GOOD
                dbm >= -110 -> SignalQualityTier.FAIR
                else -> SignalQualityTier.WEAK
            }
        }
    }

    fun frequencyToChannel(freqMhz: Int): Int {
        return when {
            freqMhz == 2484 -> 14
            freqMhz in 2412..2472 -> (freqMhz - 2412) / 5 + 1
            freqMhz in 5170..5825 -> (freqMhz - 5000) / 5
            freqMhz in 5955..7115 -> (freqMhz - 5950) / 5
            else -> 0
        }
    }

    fun frequencyToBandLabel(freqMhz: Int?): String {
        if (freqMhz == null || freqMhz <= 0) return "--"
        return when {
            freqMhz < 3000 -> "2.4 GHz"
            freqMhz < 5900 -> "5 GHz"
            else -> "6 GHz"
        }
    }
}
