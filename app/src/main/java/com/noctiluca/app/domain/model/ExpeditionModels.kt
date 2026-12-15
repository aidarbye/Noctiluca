package com.noctiluca.app.domain.model

enum class SyncState {
    LOCAL_ONLY,
    PENDING_UPLOAD,
    SYNCED,
    PENDING_DELETE
}

data class TargetObservation(
    val id: String,
    val expeditionId: String,
    val objectName: String,
    val catalogCode: String,
    val focalLengthMm: Int,
    val iso: Int,
    val shutterSeconds: Double,
    val frameCount: Int,
    val captured: Boolean,
    val fieldNotes: String,
    val createdAt: Long
) {
    val totalIntegrationMinutes: Double
        get() = (shutterSeconds * frameCount) / 60.0
}

data class Expedition(
    val id: String,
    val remoteId: String?,
    val title: String,
    val siteId: String?,
    val siteName: String?,
    val plannedDate: String,
    val gearSummary: String,
    val notes: String,
    val bortleEstimate: Int,
    val syncState: SyncState,
    val updatedAt: Long,
    val observations: List<TargetObservation> = emptyList()
) {
    val capturedCount: Int
        get() = observations.count { it.captured }

    val totalIntegrationMinutes: Double
        get() = observations.sumOf { it.totalIntegrationMinutes }
}
