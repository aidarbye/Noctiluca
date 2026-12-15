package com.noctiluca.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "kp_readings")
data class KpReadingEntity(
    @PrimaryKey
    @ColumnInfo(name = "time_tag") val timeTag: String,
    @ColumnInfo(name = "kp_value") val kpValue: Double,
    @ColumnInfo(name = "a_running") val aRunning: Int,
    @ColumnInfo(name = "station_count") val stationCount: Int,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long
)

@Entity(tableName = "space_alerts")
data class SpaceAlertEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "product_id") val productId: String,
    @ColumnInfo(name = "issued_at") val issuedAt: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "summary") val summary: String,
    @ColumnInfo(name = "severity") val severity: String,
    @ColumnInfo(name = "fetched_at") val fetchedAt: Long
)
