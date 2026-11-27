package com.example.tikiscanner.data.source

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.telephony.CellInfo
import android.telephony.CellInfoGsm
import android.telephony.CellInfoLte
import android.telephony.CellInfoNr
import android.telephony.CellInfoWcdma
import android.telephony.CellSignalStrengthGsm
import android.telephony.CellSignalStrengthLte
import android.telephony.CellSignalStrengthNr
import android.telephony.CellSignalStrengthWcdma
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.tikiscanner.data.model.CellularTelemetry
import com.example.tikiscanner.data.model.LiveTelemetryState
import com.example.tikiscanner.data.model.NetworkTransport
import com.example.tikiscanner.data.model.PermissionSummary
import com.example.tikiscanner.data.model.SignalMath
import com.example.tikiscanner.data.model.SignalQualityTier
import com.example.tikiscanner.data.model.WifiNeighbor
import com.example.tikiscanner.data.model.WifiTelemetry
import com.google.ar.core.ArCoreApk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.net.Inet4Address

class SignalTelemetryMonitor(private val context: Context) {

    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val telephonyManager =
        context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val rssiBuffer = ArrayDeque<Int>(36)
    private val cellularBuffer = ArrayDeque<Int>(36)
    private var lastScanTriggerMs = 0L

    fun currentPermissions(): PermissionSummary {
        fun granted(perm: String) =
            ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED

        val nearby = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.NEARBY_WIFI_DEVICES)
        } else {
            false
        }
        return PermissionSummary(
            cameraGranted = granted(Manifest.permission.CAMERA),
            locationGranted = granted(Manifest.permission.ACCESS_FINE_LOCATION) ||
                granted(Manifest.permission.ACCESS_COARSE_LOCATION),
            nearbyWifiGranted = nearby,
            phoneStateGranted = granted(Manifest.permission.READ_PHONE_STATE)
        )
    }

    fun checkArCoreAvailability(): Pair<Boolean, String> {
        return try {
            val availability = ArCoreApk.getInstance().checkAvailability(context)
            when {
                availability.isSupported -> true to "ARCore Ready"
                availability.isTransient -> false to "ARCore Checking"
                else -> false to "ARCore Unsupported"
            }
        } catch (_: Throwable) {
            false to "ARCore Unavailable"
        }
    }

    fun observeOrientation(): Flow<Triple<Float, Float, Float>> = callbackFlow {
        val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (sensorManager == null || rotationSensor == null) {
            trySend(Triple(0f, 0f, 0f))
            awaitClose { }
            return@callbackFlow
        }
        val rotationMatrix = FloatArray(9)
        val orientationAngles = FloatArray(3)
        var lastEmit = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val now = System.currentTimeMillis()
                if (now - lastEmit < 60L) return
                lastEmit = now
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                val azimuth = Math.toDegrees(orientationAngles[0].toDouble()).toFloat()
                val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
                val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()
                trySend(Triple(pitch, roll, (azimuth + 360f) % 360f))
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sensorManager.registerListener(listener, rotationSensor, SensorManager.SENSOR_DELAY_UI)
        awaitClose { sensorManager.unregisterListener(listener) }
    }

    fun observeTelemetry(intervalMsFlow: () -> Long, autoTriggerScan: () -> Boolean): Flow<LiveTelemetryState> =
        flow {
            val (arSupported, arStatus) = checkArCoreAvailability()
            while (true) {
                val perms = currentPermissions()
                val activeNetwork = connectivityManager.activeNetwork
                val activeCaps = activeNetwork?.let { connectivityManager.getNetworkCapabilities(it) }
                val activeLinkProps = activeNetwork?.let { connectivityManager.getLinkProperties(it) }

                val isWifiActive = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
                val isCellActive = activeCaps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true

                if (autoTriggerScan() && perms.canReadWifiSsid) {
                    val now = System.currentTimeMillis()
                    if (now - lastScanTriggerMs > 30_000L) {
                        lastScanTriggerMs = now
                        @Suppress("DEPRECATION")
                        runCatching { wifiManager.startScan() }
                    }
                }

                val wifi = readWifiTelemetry(isWifiActive, activeCaps, activeLinkProps, perms)
                val cellular = readCellularTelemetry(isCellActive, perms)

                val transport = when {
                    wifi.isConnected && isWifiActive -> NetworkTransport.WIFI
                    cellular.isAvailable && isCellActive -> NetworkTransport.CELLULAR
                    wifi.isConnected -> NetworkTransport.WIFI
                    cellular.dbm != null -> NetworkTransport.CELLULAR
                    else -> NetworkTransport.NONE
                }

                val primaryDbm = when (transport) {
                    NetworkTransport.WIFI -> wifi.rssiDbm
                    NetworkTransport.CELLULAR -> cellular.dbm
                    NetworkTransport.NONE -> null
                }

                val primaryQuality = when (transport) {
                    NetworkTransport.WIFI -> wifi.qualityPercent
                    NetworkTransport.CELLULAR -> cellular.qualityPercent
                    NetworkTransport.NONE -> 0
                }

                val primaryTier = when (transport) {
                    NetworkTransport.WIFI -> SignalMath.tierForDbm(wifi.rssiDbm, isCellular = false)
                    NetworkTransport.CELLULAR -> SignalMath.tierForDbm(cellular.dbm, isCellular = true)
                    NetworkTransport.NONE -> SignalQualityTier.OFFLINE
                }

                val sourceLabel = when (transport) {
                    NetworkTransport.WIFI -> wifi.ssid ?: "Wi-Fi Connected"
                    NetworkTransport.CELLULAR -> cellular.operatorName ?: cellular.networkType
                    NetworkTransport.NONE -> "No Active Signal"
                }

                wifi.rssiDbm?.let {
                    if (rssiBuffer.size >= 36) rssiBuffer.removeFirst()
                    rssiBuffer.addLast(it)
                }
                cellular.dbm?.let {
                    if (cellularBuffer.size >= 36) cellularBuffer.removeFirst()
                    cellularBuffer.addLast(it)
                }

                emit(
                    LiveTelemetryState(
                        activeTransport = transport,
                        primaryDbm = primaryDbm,
                        primaryQualityPercent = primaryQuality,
                        primaryTier = primaryTier,
                        primarySourceLabel = sourceLabel,
                        wifi = wifi,
                        cellular = cellular,
                        rssiHistory = rssiBuffer.toList(),
                        cellularHistory = cellularBuffer.toList(),
                        arCoreSupported = arSupported,
                        arCoreStatus = arStatus,
                        lastUpdatedMillis = System.currentTimeMillis()
                    )
                )
                delay(intervalMsFlow().coerceIn(500L, 5000L))
            }
        }.flowOn(Dispatchers.IO)

    @SuppressLint("MissingPermission")
    private fun readWifiTelemetry(
        isWifiActive: Boolean,
        activeCaps: NetworkCapabilities?,
        linkProps: LinkProperties?,
        perms: PermissionSummary
    ): WifiTelemetry {
        val isEnabled = runCatching { wifiManager.isWifiEnabled }.getOrDefault(false)
        val transportInfoWifi: WifiInfo? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            activeCaps?.transportInfo as? WifiInfo
        } else {
            null
        }
        @Suppress("DEPRECATION")
        val legacyInfo: WifiInfo? = runCatching { wifiManager.connectionInfo }.getOrNull()
        val info = transportInfoWifi ?: legacyInfo

        val rawRssi = info?.rssi?.takeIf { it in -119..-1 }
        val isConnected = isWifiActive || (info != null && info.networkId != -1 && rawRssi != null)

        val rawSsid = info?.ssid?.removePrefix("\"")?.removeSuffix("\"")
        val cleanSsid = when {
            !isConnected -> null
            rawSsid.isNullOrBlank() || rawSsid == "<unknown ssid>" -> {
                if (!perms.canReadWifiSsid) "Permission Required" else "Hidden / Unknown"
            }
            else -> rawSsid
        }

        val freqMhz = info?.frequency?.takeIf { it > 0 }
        val channel = freqMhz?.let { SignalMath.frequencyToChannel(it) }?.takeIf { it > 0 }
        val band = SignalMath.frequencyToBandLabel(freqMhz)
        val linkSpeed = info?.linkSpeed?.takeIf { it > 0 }
        val rxSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            info?.rxLinkSpeedMbps?.takeIf { it > 0 }
        } else null
        val txSpeed = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            info?.txLinkSpeedMbps?.takeIf { it > 0 }
        } else null

        val standardLabel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && info != null) {
            when (info.wifiStandard) {
                ScanResult.WIFI_STANDARD_11AC -> "Wi-Fi 5 (802.11ac)"
                ScanResult.WIFI_STANDARD_11AX -> "Wi-Fi 6 (802.11ax)"
                ScanResult.WIFI_STANDARD_11BE -> "Wi-Fi 7 (802.11be)"
                ScanResult.WIFI_STANDARD_11N -> "Wi-Fi 4 (802.11n)"
                ScanResult.WIFI_STANDARD_LEGACY -> "Legacy (802.11a/b/g)"
                else -> "Wi-Fi"
            }
        } else {
            "Wi-Fi"
        }

        val ipAddress = linkProps?.linkAddresses
            ?.firstOrNull { it.address is Inet4Address }
            ?.address?.hostAddress
            ?: info?.ipAddress?.takeIf { it != 0 }?.let { ipInt ->
                "${ipInt and 0xff}.${ipInt shr 8 and 0xff}.${ipInt shr 16 and 0xff}.${ipInt shr 24 and 0xff}"
            }

        val gateway = linkProps?.routes
            ?.firstOrNull { it.isDefaultRoute && it.gateway is Inet4Address }
            ?.gateway?.hostAddress

        val dns = linkProps?.dnsServers?.firstOrNull()?.hostAddress

        val neighbors = if (perms.canReadWifiSsid) {
            @Suppress("DEPRECATION")
            runCatching { wifiManager.scanResults }.getOrDefault(emptyList())
                .filter { it.level in -115..-1 }
                .sortedByDescending { it.level }
                .take(12)
                .map { sr ->
                    @Suppress("DEPRECATION")
                    val ssidText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        sr.wifiSsid?.toString()?.removePrefix("\"")?.removeSuffix("\"")
                    } else {
                        sr.SSID
                    }
                    WifiNeighbor(
                        ssid = ssidText?.takeIf { it.isNotBlank() } ?: "<Hidden SSID>",
                        bssid = sr.BSSID ?: "--",
                        rssiDbm = sr.level,
                        frequencyMhz = sr.frequency,
                        channel = SignalMath.frequencyToChannel(sr.frequency),
                        bandLabel = SignalMath.frequencyToBandLabel(sr.frequency),
                        security = parseSecurity(sr.capabilities)
                    )
                }
        } else {
            emptyList()
        }

        return WifiTelemetry(
            isEnabled = isEnabled,
            isConnected = isConnected,
            ssid = cleanSsid,
            bssid = info?.bssid?.takeIf { it != "02:00:00:00:00:00" },
            rssiDbm = if (isConnected) rawRssi else null,
            qualityPercent = if (isConnected) SignalMath.rssiToQualityPercent(rawRssi) else 0,
            frequencyMhz = if (isConnected) freqMhz else null,
            channel = if (isConnected) channel else null,
            bandLabel = if (isConnected) band else "--",
            linkSpeedMbps = if (isConnected) linkSpeed else null,
            rxLinkSpeedMbps = if (isConnected) rxSpeed else null,
            txLinkSpeedMbps = if (isConnected) txSpeed else null,
            wifiStandard = standardLabel,
            ipAddress = if (isConnected) ipAddress else null,
            gateway = if (isConnected) gateway else null,
            dnsServer = if (isConnected) dns else null,
            isLocationRequiredForSsid = isConnected && !perms.canReadWifiSsid,
            neighbors = neighbors
        )
    }

    @SuppressLint("MissingPermission")
    private fun readCellularTelemetry(
        isCellActive: Boolean,
        perms: PermissionSummary
    ): CellularTelemetry {
        val simStateLabel = when (runCatching { telephonyManager.simState }.getOrDefault(TelephonyManager.SIM_STATE_UNKNOWN)) {
            TelephonyManager.SIM_STATE_READY -> "Ready"
            TelephonyManager.SIM_STATE_ABSENT -> "No SIM"
            TelephonyManager.SIM_STATE_PIN_REQUIRED -> "PIN Locked"
            TelephonyManager.SIM_STATE_PUK_REQUIRED -> "PUK Locked"
            TelephonyManager.SIM_STATE_NOT_READY -> "Initializing"
            else -> "Unknown"
        }

        val networkOp = runCatching { telephonyManager.networkOperatorName }.getOrNull()?.takeIf { it.isNotBlank() }
        val simOp = runCatching { telephonyManager.simOperatorName }.getOrNull()?.takeIf { it.isNotBlank() }
        val simCountry = runCatching { telephonyManager.simCountryIso }.getOrNull()?.takeIf { it.isNotBlank() }?.uppercase()
        val isRoaming = runCatching { telephonyManager.isNetworkRoaming }.getOrDefault(false)

        val networkTypeLabel = if (perms.phoneStateGranted) {
            @Suppress("DEPRECATION")
            val typeInt = runCatching { telephonyManager.dataNetworkType }.getOrDefault(TelephonyManager.NETWORK_TYPE_UNKNOWN)
            mapNetworkType(typeInt)
        } else {
            if (isCellActive) "Cellular Active" else "Permission Needed"
        }

        var dbm: Int? = null
        var asu: Int? = null
        var bars = 0
        var rsrp: Int? = null
        var rsrq: Int? = null
        var rssnr: Int? = null
        var pci: Int? = null
        var tac: Int? = null

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val sig = runCatching { telephonyManager.signalStrength }.getOrNull()
            if (sig != null) {
                bars = sig.level
                val strengths = sig.cellSignalStrengths
                val primary = strengths.firstOrNull()
                if (primary != null) {
                    dbm = primary.dbm.takeIf { it in -145..-30 }
                    asu = primary.asuLevel.takeIf { it in 0..97 }
                    when (primary) {
                        is CellSignalStrengthLte -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                rsrp = primary.rsrp.takeIf { it in -140..-43 }
                                rsrq = primary.rsrq.takeIf { it in -34..3 }
                                rssnr = primary.rssnr.takeIf { it in -20..30 }
                            }
                        }
                        else -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && primary is CellSignalStrengthNr) {
                                rsrp = primary.ssRsrp.takeIf { it in -140..-44 }
                                rsrq = primary.ssRsrq.takeIf { it in -43..20 }
                            }
                        }
                    }
                }
            }
        }

        if (perms.canReadCellInfo) {
            val cellInfos: List<CellInfo> = runCatching { telephonyManager.allCellInfo }.getOrDefault(emptyList())
            val registered = cellInfos.firstOrNull { it.isRegistered } ?: cellInfos.firstOrNull()
            when (registered) {
                is CellInfoLte -> {
                    val s: CellSignalStrengthLte = registered.cellSignalStrength
                    if (dbm == null) dbm = s.dbm.takeIf { it in -145..-30 }
                    if (asu == null) asu = s.asuLevel.takeIf { it in 0..97 }
                    bars = maxOf(bars, s.level)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        rsrp = rsrp ?: s.rsrp.takeIf { it in -140..-43 }
                        rsrq = rsrq ?: s.rsrq.takeIf { it in -34..3 }
                        rssnr = rssnr ?: s.rssnr.takeIf { it in -20..30 }
                    }
                    pci = registered.cellIdentity.pci.takeIf { it in 0..503 }
                    tac = registered.cellIdentity.tac.takeIf { it > 0 && it != Int.MAX_VALUE }
                }
                is CellInfoWcdma -> {
                    val s: CellSignalStrengthWcdma = registered.cellSignalStrength
                    if (dbm == null) dbm = s.dbm.takeIf { it in -145..-30 }
                    bars = maxOf(bars, s.level)
                    tac = registered.cellIdentity.lac.takeIf { it > 0 && it != Int.MAX_VALUE }
                }
                is CellInfoGsm -> {
                    val s: CellSignalStrengthGsm = registered.cellSignalStrength
                    if (dbm == null) dbm = s.dbm.takeIf { it in -145..-30 }
                    bars = maxOf(bars, s.level)
                    tac = registered.cellIdentity.lac.takeIf { it > 0 && it != Int.MAX_VALUE }
                }
                else -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && registered is CellInfoNr) {
                        val s = registered.cellSignalStrength as? CellSignalStrengthNr
                        if (s != null) {
                            if (dbm == null) dbm = s.dbm.takeIf { it in -145..-30 }
                            bars = maxOf(bars, s.level)
                            rsrp = rsrp ?: s.ssRsrp.takeIf { it in -140..-44 }
                            rsrq = rsrq ?: s.ssRsrq.takeIf { it in -43..20 }
                        }
                    }
                }
            }
        }

        val isAvailable = isCellActive || dbm != null || simStateLabel == "Ready"
        return CellularTelemetry(
            isAvailable = isAvailable,
            isActiveData = isCellActive,
            networkType = networkTypeLabel,
            operatorName = networkOp,
            simOperatorName = simOp,
            simCountryIso = simCountry,
            simStateLabel = simStateLabel,
            dbm = dbm,
            asuLevel = asu,
            signalBars = bars.coerceIn(0, 4),
            qualityPercent = SignalMath.cellularDbmToQualityPercent(dbm),
            rsrpDbm = rsrp,
            rsrqDb = rsrq,
            rssnrDb = rssnr,
            pci = pci,
            tacOrLac = tac,
            isRoaming = isRoaming,
            isPermissionMissing = !perms.canReadCellInfo || !perms.phoneStateGranted
        )
    }

    private fun parseSecurity(capabilities: String?): String {
        val caps = capabilities.orEmpty()
        return when {
            caps.contains("WPA3") -> "WPA3"
            caps.contains("WPA2") -> "WPA2"
            caps.contains("WPA") -> "WPA"
            caps.contains("WEP") -> "WEP"
            else -> "OPEN"
        }
    }

    private fun mapNetworkType(type: Int): String {
        return when (type) {
            TelephonyManager.NETWORK_TYPE_NR -> "5G NR"
            TelephonyManager.NETWORK_TYPE_LTE -> "4G LTE"
            TelephonyManager.NETWORK_TYPE_HSPAP -> "3G HSPA+"
            TelephonyManager.NETWORK_TYPE_HSPA,
            TelephonyManager.NETWORK_TYPE_HSDPA,
            TelephonyManager.NETWORK_TYPE_HSUPA -> "3G HSPA"
            TelephonyManager.NETWORK_TYPE_UMTS -> "3G UMTS"
            TelephonyManager.NETWORK_TYPE_EDGE -> "2G EDGE"
            TelephonyManager.NETWORK_TYPE_GPRS -> "2G GPRS"
            TelephonyManager.NETWORK_TYPE_IWLAN -> "Wi-Fi Calling"
            else -> "Unknown"
        }
    }
}
