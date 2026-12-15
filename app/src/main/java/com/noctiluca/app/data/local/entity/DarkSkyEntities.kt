package com.noctiluca.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "dark_sky_sites")
data class DarkSkySiteEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "region") val region: String,
    @ColumnInfo(name = "latitude") val latitude: Double,
    @ColumnInfo(name = "longitude") val longitude: Double,
    @ColumnInfo(name = "bortle_class") val bortleClass: Int,
    @ColumnInfo(name = "elevation_meters") val elevationMeters: Int,
    @ColumnInfo(name = "description") val description: String,
    @ColumnInfo(name = "added_by_handle") val addedByHandle: String,
    @ColumnInfo(name = "created_at") val createdAt: String,
    @ColumnInfo(name = "report_count") val reportCount: Int,
    @ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false,
    @ColumnInfo(name = "last_cloud_cover") val lastCloudCover: Int? = null,
    @ColumnInfo(name = "last_visibility_km") val lastVisibilityKm: Double? = null,
    @ColumnInfo(name = "last_temp_c") val lastTempC: Double? = null,
    @ColumnInfo(name = "last_wind_kmh") val lastWindKmh: Double? = null,
    @ColumnInfo(name = "last_sunset") val lastSunset: String? = null,
    @ColumnInfo(name = "last_sunrise") val lastSunrise: String? = null,
    @ColumnInfo(name = "last_forecast_fetched_at") val lastForecastFetchedAt: Long? = null
)

@Entity(
    tableName = "hourly_forecasts",
    foreignKeys = [
        ForeignKey(
            entity = DarkSkySiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["site_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["site_id"])]
)
data class HourlyForecastEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "row_id") val rowId: Long = 0L,
    @ColumnInfo(name = "site_id") val siteId: String,
    @ColumnInfo(name = "time_label") val timeLabel: String,
    @ColumnInfo(name = "cloud_cover_percent") val cloudCoverPercent: Int,
    @ColumnInfo(name = "temperature_c") val temperatureC: Double,
    @ColumnInfo(name = "visibility_km") val visibilityKm: Double,
    @ColumnInfo(name = "slot_order") val slotOrder: Int
)

@Entity(
    tableName = "sky_reports",
    foreignKeys = [
        ForeignKey(
            entity = DarkSkySiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["site_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["site_id"])]
)
data class SkyReportEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "site_id") val siteId: String,
    @ColumnInfo(name = "author_handle") val authorHandle: String,
    @ColumnInfo(name = "observed_bortle") val observedBortle: Int,
    @ColumnInfo(name = "transparency_rating") val transparencyRating: Int,
    @ColumnInfo(name = "seeing_rating") val seeingRating: Int,
    @ColumnInfo(name = "notes") val notes: String,
    @ColumnInfo(name = "created_at") val createdAt: String
)
