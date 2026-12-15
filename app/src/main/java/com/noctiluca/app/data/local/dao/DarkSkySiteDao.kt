package com.noctiluca.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.noctiluca.app.data.local.entity.DarkSkySiteEntity
import com.noctiluca.app.data.local.entity.HourlyForecastEntity
import com.noctiluca.app.data.local.entity.SkyReportEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DarkSkySiteDao {
    @Query("SELECT * FROM dark_sky_sites ORDER BY is_favorite DESC, bortle_class ASC, name ASC")
    fun observeSites(): Flow<List<DarkSkySiteEntity>>

    @Query("SELECT * FROM dark_sky_sites WHERE id = :siteId")
    fun observeSiteById(siteId: String): Flow<DarkSkySiteEntity?>

    @Query("SELECT * FROM dark_sky_sites WHERE id = :siteId")
    suspend fun getSiteById(siteId: String): DarkSkySiteEntity?

    @Query("SELECT * FROM dark_sky_sites")
    suspend fun getAllSitesSnapshot(): List<DarkSkySiteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSites(sites: List<DarkSkySiteEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSite(site: DarkSkySiteEntity)

    @Query("UPDATE dark_sky_sites SET is_favorite = :isFavorite WHERE id = :siteId")
    suspend fun setFavorite(siteId: String, isFavorite: Boolean)

    @Query(
        """
        UPDATE dark_sky_sites
        SET last_cloud_cover = :cloudCover,
            last_visibility_km = :visibilityKm,
            last_temp_c = :tempC,
            last_wind_kmh = :windKmh,
            last_sunset = :sunset,
            last_sunrise = :sunrise,
            last_forecast_fetched_at = :fetchedAt
        WHERE id = :siteId
        """
    )
    suspend fun updateSiteWeather(
        siteId: String,
        cloudCover: Int,
        visibilityKm: Double,
        tempC: Double,
        windKmh: Double,
        sunset: String,
        sunrise: String,
        fetchedAt: Long
    )

    @Query("SELECT * FROM hourly_forecasts WHERE site_id = :siteId ORDER BY slot_order ASC")
    fun observeHourlyForecast(siteId: String): Flow<List<HourlyForecastEntity>>

    @Query("DELETE FROM hourly_forecasts WHERE site_id = :siteId")
    suspend fun deleteHourlyForecast(siteId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHourlyForecast(slots: List<HourlyForecastEntity>)

    @Transaction
    suspend fun saveSiteForecast(
        siteId: String,
        cloudCover: Int,
        visibilityKm: Double,
        tempC: Double,
        windKmh: Double,
        sunset: String,
        sunrise: String,
        fetchedAt: Long,
        slots: List<HourlyForecastEntity>
    ) {
        updateSiteWeather(
            siteId = siteId,
            cloudCover = cloudCover,
            visibilityKm = visibilityKm,
            tempC = tempC,
            windKmh = windKmh,
            sunset = sunset,
            sunrise = sunrise,
            fetchedAt = fetchedAt
        )
        deleteHourlyForecast(siteId)
        insertHourlyForecast(slots)
    }

    @Query("SELECT * FROM sky_reports WHERE site_id = :siteId ORDER BY created_at DESC")
    fun observeReportsForSite(siteId: String): Flow<List<SkyReportEntity>>

    @Query("DELETE FROM sky_reports WHERE site_id = :siteId")
    suspend fun deleteReportsForSite(siteId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReports(reports: List<SkyReportEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: SkyReportEntity)

    @Query("UPDATE dark_sky_sites SET report_count = (SELECT COUNT(*) FROM sky_reports WHERE site_id = :siteId) WHERE id = :siteId")
    suspend fun refreshReportCount(siteId: String)

    @Transaction
    suspend fun replaceReportsForSite(siteId: String, reports: List<SkyReportEntity>) {
        deleteReportsForSite(siteId)
        insertReports(reports)
        refreshReportCount(siteId)
    }
}
