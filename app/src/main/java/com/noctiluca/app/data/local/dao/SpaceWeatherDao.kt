package com.noctiluca.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.noctiluca.app.data.local.entity.KpReadingEntity
import com.noctiluca.app.data.local.entity.SpaceAlertEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpaceWeatherDao {
    @Query("SELECT * FROM kp_readings ORDER BY time_tag ASC")
    fun observeKpReadings(): Flow<List<KpReadingEntity>>

    @Query("SELECT * FROM space_alerts ORDER BY issued_at DESC")
    fun observeSpaceAlerts(): Flow<List<SpaceAlertEntity>>

    @Query("SELECT MAX(fetched_at) FROM kp_readings")
    suspend fun getLastKpFetchTime(): Long?

    @Query("DELETE FROM kp_readings")
    suspend fun clearKpReadings()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertKpReadings(readings: List<KpReadingEntity>)

    @Query("DELETE FROM space_alerts")
    suspend fun clearSpaceAlerts()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpaceAlerts(alerts: List<SpaceAlertEntity>)

    @Transaction
    suspend fun replaceWeatherSnapshot(
        readings: List<KpReadingEntity>,
        alerts: List<SpaceAlertEntity>
    ) {
        clearKpReadings()
        insertKpReadings(readings)
        clearSpaceAlerts()
        insertSpaceAlerts(alerts)
    }
}
