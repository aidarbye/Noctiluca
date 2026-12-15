package com.noctiluca.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "expeditions",
    foreignKeys = [
        ForeignKey(
            entity = DarkSkySiteEntity::class,
            parentColumns = ["id"],
            childColumns = ["site_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["site_id"]), Index(value = ["owner_user_id"])]
)
data class ExpeditionEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "remote_id") val remoteId: String? = null,
    @ColumnInfo(name = "owner_user_id") val ownerUserId: String? = null,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "site_id") val siteId: String? = null,
    @ColumnInfo(name = "planned_date") val plannedDate: String,
    @ColumnInfo(name = "gear_summary") val gearSummary: String,
    @ColumnInfo(name = "notes") val notes: String,
    @ColumnInfo(name = "bortle_estimate", defaultValue = "4") val bortleEstimate: Int = 4,
    @ColumnInfo(name = "sync_state") val syncState: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long
)

@Entity(
    tableName = "target_observations",
    foreignKeys = [
        ForeignKey(
            entity = ExpeditionEntity::class,
            parentColumns = ["id"],
            childColumns = ["expedition_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["expedition_id"])]
)
data class TargetObservationEntity(
    @PrimaryKey
    @ColumnInfo(name = "id") val id: String,
    @ColumnInfo(name = "expedition_id") val expeditionId: String,
    @ColumnInfo(name = "object_name") val objectName: String,
    @ColumnInfo(name = "catalog_code") val catalogCode: String,
    @ColumnInfo(name = "focal_length_mm") val focalLengthMm: Int,
    @ColumnInfo(name = "iso") val iso: Int,
    @ColumnInfo(name = "shutter_seconds") val shutterSeconds: Double,
    @ColumnInfo(name = "frame_count") val frameCount: Int,
    @ColumnInfo(name = "captured") val captured: Boolean,
    @ColumnInfo(name = "field_notes") val fieldNotes: String,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

data class ExpeditionWithDetails(
    @Embedded val expedition: ExpeditionEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "expedition_id"
    )
    val observations: List<TargetObservationEntity>,
    @Relation(
        parentColumn = "site_id",
        entityColumn = "id"
    )
    val site: DarkSkySiteEntity?
)
