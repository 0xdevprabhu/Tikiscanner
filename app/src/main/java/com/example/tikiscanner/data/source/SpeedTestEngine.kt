package com.example.tikiscanner.data.source

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.tikiscanner.data.model.SpeedTestPhase
import com.example.tikiscanner.data.model.SpeedTestState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.isActive
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import kotlin.math.abs

class SpeedTestEngine(private val context: Context) {

    fun runSpeedTest(): Flow<SpeedTestState> = flow {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.activeNetwork?.let { cm.getNetworkCapabilities(it) }
        val hasInternet = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        if (!hasInternet) {
            emit(
                SpeedTestState(
                    phase = SpeedTestPhase.ERROR,
                    errorMessage = "No active internet connection detected."
                )
            )
            return@flow
        }

        // Phase 1: Ping & Jitter (5 TCP handshake probes to 1.1.1.1:443)
        emit(SpeedTestState(phase = SpeedTestPhase.PING, progress = 0.05f, serverLabel = "Cloudflare Edge"))
        val pingSamples = mutableListOf<Int>()
        for (i in 0 until 5) {
            if (!currentCoroutineContext().isActive) return@flow
            val rtt = measureTcpPing("1.1.1.1", 443)
            if (rtt != null) pingSamples.add(rtt)
            emit(
                SpeedTestState(
                    phase = SpeedTestPhase.PING,
                    progress = 0.05f + (i + 1) * 0.03f,
                    pingMs = pingSamples.minOrNull(),
                    serverLabel = "Cloudflare Edge"
                )
            )
        }
        if (pingSamples.isEmpty()) {
            emit(
                SpeedTestState(
                    phase = SpeedTestPhase.ERROR,
                    errorMessage = "Unable to reach test server (timeout or blocked)."
                )
            )
            return@flow
        }

        val avgPing = pingSamples.average().toInt()
        val jitter = if (pingSamples.size > 1) {
            pingSamples.zipWithNext { a, b -> abs(a - b) }.average().toInt()
        } else 0

        // Phase 2: Real HTTP Download (up to 10 MB or 5 seconds)
        val dlSamples = mutableListOf<Float>()
        val finalDownload = try {
            measureDownload(
                urlString = "https://speed.cloudflare.com/__down?bytes=10000000",
                maxDurationMs = 5000L
            ) { instantMbps, progress ->
                dlSamples.add(instantMbps)
                emit(
                    SpeedTestState(
                        phase = SpeedTestPhase.DOWNLOAD,
                        progress = 0.20f + progress * 0.40f,
                        currentMbps = instantMbps,
                        pingMs = avgPing,
                        jitterMs = jitter,
                        samplesMbps = dlSamples.takeLast(32),
                        serverLabel = "Cloudflare Edge"
                    )
                )
            }
        } catch (e: Exception) {
            emit(
                SpeedTestState(
                    phase = SpeedTestPhase.ERROR,
                    pingMs = avgPing,
                    jitterMs = jitter,
                    errorMessage = "Download failed: ${e.localizedMessage ?: "Network error"}"
                )
            )
            return@flow
        }

        // Phase 3: Real HTTP Upload (up to 2.5 MB or 4.5 seconds)
        val ulSamples = mutableListOf<Float>()
        val finalUpload = try {
            measureUpload(
                urlString = "https://speed.cloudflare.com/__up",
                totalBytes = 2_500_000,
                maxDurationMs = 4500L
            ) { instantMbps, progress ->
                ulSamples.add(instantMbps)
                emit(
                    SpeedTestState(
                        phase = SpeedTestPhase.UPLOAD,
                        progress = 0.60f + progress * 0.38f,
                        currentMbps = instantMbps,
                        downloadMbps = finalDownload,
                        pingMs = avgPing,
                        jitterMs = jitter,
                        samplesMbps = ulSamples.takeLast(32),
                        serverLabel = "Cloudflare Edge"
                    )
                )
            }
        } catch (e: Exception) {
            emit(
                SpeedTestState(
                    phase = SpeedTestPhase.ERROR,
                    downloadMbps = finalDownload,
                    pingMs = avgPing,
                    jitterMs = jitter,
                    errorMessage = "Upload failed: ${e.localizedMessage ?: "Network error"}"
                )
            )
            return@flow
        }

        emit(
            SpeedTestState(
                phase = SpeedTestPhase.COMPLETED,
                progress = 1f,
                currentMbps = finalDownload,
                downloadMbps = finalDownload,
                uploadMbps = finalUpload,
                pingMs = avgPing,
                jitterMs = jitter,
                samplesMbps = (dlSamples + ulSamples).takeLast(32),
                serverLabel = "Cloudflare Edge"
            )
        )
    }.flowOn(Dispatchers.IO)

    private fun measureTcpPing(host: String, port: Int): Int? {
        return try {
            val socket = Socket()
            val start = System.nanoTime()
            socket.connect(InetSocketAddress(host, port), 2500)
            val elapsedMs = ((System.nanoTime() - start) / 1_000_000L).toInt()
            socket.close()
            elapsedMs.coerceAtLeast(1)
        } catch (_: Exception) {
            null
        }
    }

    private suspend fun measureDownload(
        urlString: String,
        maxDurationMs: Long,
        onSample: suspend (mbps: Float, progress: Float) -> Unit
    ): Float {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 6000
            readTimeout = 6000
            useCaches = false
        }
        conn.connect()
        if (conn.responseCode !in 200..299) {
            conn.disconnect()
            throw IllegalStateException("HTTP ${conn.responseCode}")
        }

        val buffer = ByteArray(16 * 1024)
        var totalBytes = 0L
        val startNs = System.nanoTime()
        var lastEmitNs = startNs
        var bytesInWindow = 0L

        conn.inputStream.use { input: InputStream ->
            while (currentCoroutineContext().isActive) {
                val read = input.read(buffer)
                if (read == -1) break
                totalBytes += read
                bytesInWindow += read
                val nowNs = System.nanoTime()
                val elapsedMs = (nowNs - startNs) / 1_000_000L
                val windowNs = nowNs - lastEmitNs
                if (windowNs >= 180_000_000L) {
                    val mbps = (bytesInWindow * 8f) / (windowNs / 1_000_000_000f) / 1_000_000f
                    val progress = (elapsedMs.toFloat() / maxDurationMs).coerceIn(0f, 1f)
                    onSample(mbps.coerceAtLeast(0f), progress)
                    lastEmitNs = nowNs
                    bytesInWindow = 0L
                }
                if (elapsedMs >= maxDurationMs) break
            }
        }
        conn.disconnect()

        val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000f).coerceAtLeast(0.05f)
        return ((totalBytes * 8f) / totalSec) / 1_000_000f
    }

    private suspend fun measureUpload(
        urlString: String,
        totalBytes: Int,
        maxDurationMs: Long,
        onSample: suspend (mbps: Float, progress: Float) -> Unit
    ): Float {
        val url = URL(urlString)
        val conn = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 6000
            readTimeout = 6000
            setChunkedStreamingMode(16 * 1024)
            setRequestProperty("Content-Type", "application/octet-stream")
        }

        val chunk = ByteArray(16 * 1024) { 0x55 }
        var sentBytes = 0
        val startNs = System.nanoTime()
        var lastEmitNs = startNs
        var bytesInWindow = 0L

        conn.outputStream.use { out ->
            while (sentBytes < totalBytes && currentCoroutineContext().isActive) {
                val toWrite = minOf(chunk.size, totalBytes - sentBytes)
                out.write(chunk, 0, toWrite)
                sentBytes += toWrite
                bytesInWindow += toWrite
                val nowNs = System.nanoTime()
                val elapsedMs = (nowNs - startNs) / 1_000_000L
                val windowNs = nowNs - lastEmitNs
                if (windowNs >= 180_000_000L) {
                    val mbps = (bytesInWindow * 8f) / (windowNs / 1_000_000_000f) / 1_000_000f
                    val progress = maxOf(
                        sentBytes.toFloat() / totalBytes,
                        elapsedMs.toFloat() / maxDurationMs
                    ).coerceIn(0f, 1f)
                    onSample(mbps.coerceAtLeast(0f), progress)
                    lastEmitNs = nowNs
                    bytesInWindow = 0L
                }
                if (elapsedMs >= maxDurationMs) break
            }
            out.flush()
        }
        runCatching { conn.inputStream.close() }
        conn.disconnect()

        val totalSec = ((System.nanoTime() - startNs) / 1_000_000_000f).coerceAtLeast(0.05f)
        return ((sentBytes * 8f) / totalSec) / 1_000_000f
    }
}
