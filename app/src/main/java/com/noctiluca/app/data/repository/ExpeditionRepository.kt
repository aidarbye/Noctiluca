package com.noctiluca.app.data.repository

import com.noctiluca.app.data.local.dao.ExpeditionDao
import com.noctiluca.app.data.local.entity.ExpeditionEntity
import com.noctiluca.app.data.local.entity.TargetObservationEntity
import com.noctiluca.app.data.local.preferences.UserPreferencesStore
import com.noctiluca.app.data.mapper.toDomain
import com.noctiluca.app.data.mapper.toEntity
import com.noctiluca.app.data.mapper.toSyncDto
import com.noctiluca.app.data.remote.NetworkErrorMapper
import com.noctiluca.app.data.remote.api.NoctilucaBackendApi
import com.noctiluca.app.data.remote.dto.UpsertExpeditionRequestDto
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.Expedition
import com.noctiluca.app.domain.model.SyncState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

data class ExpeditionSyncSummary(
    val uploadedCount: Int,
    val deletedCount: Int,
    val pulledCount: Int
) {
    val totalChanges: Int
        get() = uploadedCount + deletedCount + pulledCount
}

class ExpeditionRepository(
    private val expeditionDao: ExpeditionDao,
    private val backendApi: NoctilucaBackendApi,
    private val preferencesStore: UserPreferencesStore
) {
    fun observeExpeditions(): Flow<List<Expedition>> {
        return expeditionDao.observeExpeditions().map { list ->
            list.map { it.toDomain() }
        }
    }

    fun observeExpedition(expeditionId: String): Flow<Expedition?> {
        return expeditionDao.observeExpeditionById(expeditionId).map { it?.toDomain() }
    }

    fun observePendingSyncCount(): Flow<Int> = expeditionDao.observePendingSyncCount()

    suspend fun createExpedition(
        title: String,
        siteId: String?,
        plannedDate: String,
        gearSummary: String,
        notes: String,
        bortleEstimate: Int
    ): String {
        val session = preferencesStore.getSessionSnapshot()
        val id = "local-exp-${UUID.randomUUID().toString().take(10)}"
        val syncState = if (session.isAuthenticated) {
            SyncState.PENDING_UPLOAD
        } else {
            SyncState.LOCAL_ONLY
        }
        val entity = ExpeditionEntity(
            id = id,
            remoteId = null,
            ownerUserId = session.profile?.id,
            title = title.trim(),
            siteId = siteId,
            plannedDate = plannedDate.trim(),
            gearSummary = gearSummary.trim(),
            notes = notes.trim(),
            bortleEstimate = bortleEstimate.coerceIn(1, 9),
            syncState = syncState.name,
            updatedAt = System.currentTimeMillis()
        )
        expeditionDao.upsertExpedition(entity)
        return id
    }

    suspend fun updateExpedition(
        expeditionId: String,
        title: String,
        siteId: String?,
        plannedDate: String,
        gearSummary: String,
        notes: String,
        bortleEstimate: Int
    ) {
        val existing = expeditionDao.getExpeditionById(expeditionId)?.expedition ?: return
        val session = preferencesStore.getSessionSnapshot()
        val syncState = if (session.isAuthenticated) {
            SyncState.PENDING_UPLOAD
        } else {
            SyncState.LOCAL_ONLY
        }
        expeditionDao.updateExpedition(
            existing.copy(
                title = title.trim(),
                siteId = siteId,
                plannedDate = plannedDate.trim(),
                gearSummary = gearSummary.trim(),
                notes = notes.trim(),
                bortleEstimate = bortleEstimate.coerceIn(1, 9),
                ownerUserId = session.profile?.id ?: existing.ownerUserId,
                syncState = syncState.name,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteExpedition(expeditionId: String) {
        val existing = expeditionDao.getExpeditionById(expeditionId)?.expedition ?: return
        val session = preferencesStore.getSessionSnapshot()
        if (session.isAuthenticated && !existing.remoteId.isNullOrBlank()) {
            expeditionDao.updateSyncState(
                expeditionId = expeditionId,
                syncState = SyncState.PENDING_DELETE.name,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            expeditionDao.deleteExpeditionById(expeditionId)
        }
    }

    suspend fun upsertObservation(
        expeditionId: String,
        observationId: String?,
        objectName: String,
        catalogCode: String,
        focalLengthMm: Int,
        iso: Int,
        shutterSeconds: Double,
        frameCount: Int,
        captured: Boolean,
        fieldNotes: String
    ) {
        val now = System.currentTimeMillis()
        val id = observationId ?: "obs-${UUID.randomUUID().toString().take(10)}"
        expeditionDao.upsertObservation(
            TargetObservationEntity(
                id = id,
                expeditionId = expeditionId,
                objectName = objectName.trim(),
                catalogCode = catalogCode.trim().uppercase(),
                focalLengthMm = focalLengthMm,
                iso = iso,
                shutterSeconds = shutterSeconds,
                frameCount = frameCount,
                captured = captured,
                fieldNotes = fieldNotes.trim(),
                createdAt = now
            )
        )
        markExpeditionDirty(expeditionId, now)
    }

    suspend fun toggleObservationCaptured(
        expeditionId: String,
        observationId: String,
        captured: Boolean
    ) {
        expeditionDao.setObservationCaptured(observationId, captured)
        markExpeditionDirty(expeditionId, System.currentTimeMillis())
    }

    suspend fun deleteObservation(expeditionId: String, observationId: String) {
        expeditionDao.deleteObservationById(observationId)
        markExpeditionDirty(expeditionId, System.currentTimeMillis())
    }

    private suspend fun markExpeditionDirty(expeditionId: String, timestamp: Long) {
        val session = preferencesStore.getSessionSnapshot()
        val nextState = if (session.isAuthenticated) {
            SyncState.PENDING_UPLOAD
        } else {
            SyncState.LOCAL_ONLY
        }
        expeditionDao.updateSyncState(expeditionId, nextState.name, timestamp)
    }

    suspend fun syncWithCloud(): AppResult<ExpeditionSyncSummary> {
        val session = preferencesStore.getSessionSnapshot()
        val userId = session.profile?.id
        if (!session.isAuthenticated || userId.isNullOrBlank()) {
            return AppResult.Error(
                message = "Sign in to synchronize field logs with the cloud.",
                statusCode = 401,
                isAuthError = true
            )
        }
        return try {
            var uploaded = 0
            var deleted = 0
            var pulled = 0

            val pendingDeletes = expeditionDao.getPendingDeleteExpeditions()
            for (item in pendingDeletes) {
                if (!item.remoteId.isNullOrBlank()) {
                    backendApi.deleteExpedition(item.remoteId)
                    deleted++
                }
                expeditionDao.deleteExpeditionById(item.id)
            }

            val pendingUploads = expeditionDao.getPendingUploadExpeditions()
            for (item in pendingUploads) {
                val request = UpsertExpeditionRequestDto(
                    clientId = item.expedition.id,
                    title = item.expedition.title,
                    siteId = item.expedition.siteId,
                    plannedDate = item.expedition.plannedDate,
                    gearSummary = item.expedition.gearSummary,
                    notes = item.expedition.notes,
                    updatedAt = item.expedition.updatedAt,
                    observations = item.observations.map { it.toSyncDto() }
                )
                val remote = backendApi.upsertExpedition(request)
                expeditionDao.markSynced(
                    expeditionId = item.expedition.id,
                    remoteId = remote.id,
                    ownerUserId = userId
                )
                uploaded++
            }

            val remoteResponse = backendApi.getExpeditions()
            for (remoteExp in remoteResponse.expeditions) {
                val localId = remoteExp.clientId.ifBlank { remoteExp.id }
                val existingLocal = expeditionDao.getExpeditionById(localId)
                val shouldApplyRemote = existingLocal == null ||
                    existingLocal.expedition.syncState == SyncState.SYNCED.name
                if (shouldApplyRemote &&
                    (existingLocal == null || remoteExp.updatedAt > existingLocal.expedition.updatedAt)
                ) {
                    val (expEntity, obsEntities) = remoteExp.toEntity(userId)
                    expeditionDao.replaceExpeditionWithObservations(expEntity, obsEntities)
                    pulled++
                }
            }

            AppResult.Success(
                ExpeditionSyncSummary(
                    uploadedCount = uploaded,
                    deletedCount = deleted,
                    pulledCount = pulled
                )
            )
        } catch (t: Throwable) {
            val error = NetworkErrorMapper.toError(t)
            if (error.statusCode == 401) {
                preferencesStore.clearSession()
            }
            error
        }
    }
}
