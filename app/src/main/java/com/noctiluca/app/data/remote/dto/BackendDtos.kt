package com.noctiluca.app.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ApiErrorDto(
    val error: String = "Unexpected server error"
)

@Serializable
data class RegisterRequestDto(
    val email: String,
    val password: String,
    val displayName: String,
    val observatoryHandle: String,
    val homeBortle: Int,
    val primaryOptics: String
)

@Serializable
data class LoginRequestDto(
    val email: String,
    val password: String
)

@Serializable
data class UserProfileDto(
    val id: String,
    val email: String,
    val displayName: String,
    val observatoryHandle: String,
    val homeBortle: Int = 5,
    val primaryOptics: String = "",
    val bio: String = "",
    val joinedAt: String = "",
    val expeditionCount: Int = 0,
    val observationCount: Int = 0,
    val contributedSitesCount: Int = 0,
    val reportsCount: Int = 0
)

@Serializable
data class AuthResponseDto(
    val token: String,
    val user: UserProfileDto
)

@Serializable
data class LogoutResponseDto(
    val loggedOut: Boolean = true
)

@Serializable
data class UpdateProfileRequestDto(
    val displayName: String,
    val observatoryHandle: String,
    val homeBortle: Int,
    val primaryOptics: String,
    val bio: String
)

@Serializable
data class DarkSkySiteDto(
    val id: String,
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val bortleClass: Int,
    val elevationMeters: Int,
    val description: String,
    val addedByHandle: String,
    val createdAt: String,
    val reportCount: Int = 0
)

@Serializable
data class SitesResponseDto(
    val sites: List<DarkSkySiteDto>
)

@Serializable
data class CreateSiteRequestDto(
    val name: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
    val bortleClass: Int,
    val elevationMeters: Int,
    val description: String
)

@Serializable
data class SkyReportDto(
    val id: String,
    val siteId: String,
    val authorHandle: String,
    val observedBortle: Int,
    val transparencyRating: Int,
    val seeingRating: Int,
    val notes: String,
    val createdAt: String
)

@Serializable
data class ReportsResponseDto(
    val reports: List<SkyReportDto>
)

@Serializable
data class CreateReportRequestDto(
    val observedBortle: Int,
    val transparencyRating: Int,
    val seeingRating: Int,
    val notes: String
)

@Serializable
data class TargetObservationSyncDto(
    val id: String = "",
    val clientId: String,
    val objectName: String,
    val catalogCode: String,
    val focalLengthMm: Int,
    val iso: Int,
    val shutterSeconds: Double,
    val frameCount: Int,
    val captured: Boolean,
    val fieldNotes: String,
    val createdAt: Long
)

@Serializable
data class ExpeditionSyncDto(
    val id: String,
    val clientId: String,
    val title: String,
    val siteId: String? = null,
    val plannedDate: String,
    val gearSummary: String,
    val notes: String,
    val updatedAt: Long,
    val observations: List<TargetObservationSyncDto> = emptyList()
)

@Serializable
data class ExpeditionsResponseDto(
    val expeditions: List<ExpeditionSyncDto>
)

@Serializable
data class UpsertExpeditionRequestDto(
    val clientId: String,
    val title: String,
    val siteId: String? = null,
    val plannedDate: String,
    val gearSummary: String,
    val notes: String,
    val updatedAt: Long,
    val observations: List<TargetObservationSyncDto>
)

@Serializable
data class DeleteResponseDto(
    val deleted: Boolean = true
)
