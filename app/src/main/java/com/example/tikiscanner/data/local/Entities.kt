package com.example.tikiscanner.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "scan_sessions")
data class ScanSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val environmentType: String,
    val createdAt: Long = System.currentTimeMillis(),
    val notes: String = ""
)

@Entity(
    tableName = "signal_measurements",
    foreignKeys = [
        ForeignKey(
            entity = ScanSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId"), Index("timestamp")]
)
data class SignalMeasurementEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val sessionId: Long,
    val timestamp: Long = System.currentTimeMillis(),
    val transportType: String, // "WIFI" or "CELLULAR" or "NONE"
    val dbm: Int?,
    val qualityPercent: Int,
    val networkName: String,
    val networkSubtype: String,
    val frequencyMhz: Int? = null,
    val linkSpeedMbps: Int? = null,
    val locationLabel: String,
    val mapX: Float? = null,
    val mapY: Float? = null,
    val isManualPlacement: Boolean = false,
    val notes: String = ""
)

@Entity(tableName = "speed_test_results")
data class SpeedTestResultEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestamp: Long = System.currentTimeMillis(),
    val downloadMbps: Float,
    val uploadMbps: Float,
    val pingMs: Int,
    val jitterMs: Int,
    val transportType: String,
    val networkName: String,
    val serverLabel: String
)
