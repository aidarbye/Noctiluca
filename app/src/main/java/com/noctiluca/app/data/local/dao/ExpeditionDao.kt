package com.noctiluca.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.noctiluca.app.data.local.entity.ExpeditionEntity
import com.noctiluca.app.data.local.entity.ExpeditionWithDetails
import com.noctiluca.app.data.local.entity.TargetObservationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpeditionDao {
    @Transaction
    @Query("SELECT * FROM expeditions WHERE sync_state != 'PENDING_DELETE' ORDER BY updated_at DESC")
    fun observeExpeditions(): Flow<List<ExpeditionWithDetails>>

    @Transaction
    @Query("SELECT * FROM expeditions WHERE id = :expeditionId")
    fun observeExpeditionById(expeditionId: String): Flow<ExpeditionWithDetails?>

    @Transaction
    @Query("SELECT * FROM expeditions WHERE id = :expeditionId")
    suspend fun getExpeditionById(expeditionId: String): ExpeditionWithDetails?

    @Transaction
    @Query("SELECT * FROM expeditions WHERE sync_state IN ('PENDING_UPLOAD', 'LOCAL_ONLY')")
    suspend fun getPendingUploadExpeditions(): List<ExpeditionWithDetails>

    @Query("SELECT * FROM expeditions WHERE sync_state = 'PENDING_DELETE'")
    suspend fun getPendingDeleteExpeditions(): List<ExpeditionEntity>

    @Query("SELECT COUNT(*) FROM expeditions WHERE sync_state IN ('PENDING_UPLOAD', 'PENDING_DELETE')")
    fun observePendingSyncCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExpedition(expedition: ExpeditionEntity)

    @Update
    suspend fun updateExpedition(expedition: ExpeditionEntity)

    @Query("DELETE FROM expeditions WHERE id = :expeditionId")
    suspend fun deleteExpeditionById(expeditionId: String)

    @Query("UPDATE expeditions SET sync_state = :syncState, updated_at = :updatedAt WHERE id = :expeditionId")
    suspend fun updateSyncState(expeditionId: String, syncState: String, updatedAt: Long)

    @Query(
        """
        UPDATE expeditions
        SET remote_id = :remoteId,
            owner_user_id = :ownerUserId,
            sync_state = 'SYNCED'
        WHERE id = :expeditionId
        """
    )
    suspend fun markSynced(expeditionId: String, remoteId: String, ownerUserId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertObservation(observation: TargetObservationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertObservations(observations: List<TargetObservationEntity>)

    @Query("DELETE FROM target_observations WHERE id = :observationId")
    suspend fun deleteObservationById(observationId: String)

    @Query("DELETE FROM target_observations WHERE expedition_id = :expeditionId")
    suspend fun deleteObservationsForExpedition(expeditionId: String)

    @Query("UPDATE target_observations SET captured = :captured WHERE id = :observationId")
    suspend fun setObservationCaptured(observationId: String, captured: Boolean)

    @Transaction
    suspend fun replaceExpeditionWithObservations(
        expedition: ExpeditionEntity,
        observations: List<TargetObservationEntity>
    ) {
        upsertExpedition(expedition)
        deleteObservationsForExpedition(expedition.id)
        if (observations.isNotEmpty()) {
            upsertObservations(observations)
        }
    }
}
