package com.example.tikiscanner.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {
    @Query("SELECT * FROM scan_sessions ORDER BY createdAt DESC")
    fun observeAllSessions(): Flow<List<ScanSessionEntity>>

    @Query("SELECT * FROM scan_sessions ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestSession(): ScanSessionEntity?

    @Query("SELECT * FROM scan_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): ScanSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: ScanSessionEntity): Long

    @Query("DELETE FROM scan_sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)

    @Query("DELETE FROM scan_sessions")
    suspend fun deleteAllSessions()
}

@Dao
interface MeasurementDao {
    @Query("SELECT * FROM signal_measurements ORDER BY timestamp DESC")
    fun observeAllMeasurements(): Flow<List<SignalMeasurementEntity>>

    @Query("SELECT * FROM signal_measurements WHERE sessionId = :sessionId ORDER BY timestamp DESC")
    fun observeMeasurementsForSession(sessionId: Long): Flow<List<SignalMeasurementEntity>>

    @Query("SELECT * FROM signal_measurements ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentMeasurements(limit: Int = 6): Flow<List<SignalMeasurementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeasurement(measurement: SignalMeasurementEntity): Long

    @Query("UPDATE signal_measurements SET mapX = :mapX, mapY = :mapY WHERE id = :id")
    suspend fun updateCoordinates(id: Long, mapX: Float, mapY: Float)

    @Query("DELETE FROM signal_measurements WHERE id = :id")
    suspend fun deleteMeasurement(id: Long)

    @Query("DELETE FROM signal_measurements")
    suspend fun deleteAllMeasurements()
}

@Dao
interface SpeedTestDao {
    @Query("SELECT * FROM speed_test_results ORDER BY timestamp DESC")
    fun observeAllResults(): Flow<List<SpeedTestResultEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: SpeedTestResultEntity): Long

    @Query("DELETE FROM speed_test_results WHERE id = :id")
    suspend fun deleteResult(id: Long)

    @Query("DELETE FROM speed_test_results")
    suspend fun deleteAllResults()
}
