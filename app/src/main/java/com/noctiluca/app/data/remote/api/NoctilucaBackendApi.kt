package com.noctiluca.app.data.remote.api

import com.noctiluca.app.data.remote.dto.AuthResponseDto
import com.noctiluca.app.data.remote.dto.CreateReportRequestDto
import com.noctiluca.app.data.remote.dto.CreateSiteRequestDto
import com.noctiluca.app.data.remote.dto.DarkSkySiteDto
import com.noctiluca.app.data.remote.dto.DeleteResponseDto
import com.noctiluca.app.data.remote.dto.ExpeditionSyncDto
import com.noctiluca.app.data.remote.dto.ExpeditionsResponseDto
import com.noctiluca.app.data.remote.dto.LoginRequestDto
import com.noctiluca.app.data.remote.dto.LogoutResponseDto
import com.noctiluca.app.data.remote.dto.RegisterRequestDto
import com.noctiluca.app.data.remote.dto.ReportsResponseDto
import com.noctiluca.app.data.remote.dto.SitesResponseDto
import com.noctiluca.app.data.remote.dto.SkyReportDto
import com.noctiluca.app.data.remote.dto.UpdateProfileRequestDto
import com.noctiluca.app.data.remote.dto.UpsertExpeditionRequestDto
import com.noctiluca.app.data.remote.dto.UserProfileDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path

interface NoctilucaBackendApi {
    @POST("api/auth/register")
    suspend fun register(@Body request: RegisterRequestDto): AuthResponseDto

    @POST("api/auth/login")
    suspend fun login(@Body request: LoginRequestDto): AuthResponseDto

    @POST("api/auth/logout")
    suspend fun logout(): LogoutResponseDto

    @GET("api/auth/me")
    suspend fun getCurrentUser(): UserProfileDto

    @PATCH("api/profile")
    suspend fun updateProfile(@Body request: UpdateProfileRequestDto): UserProfileDto

    @GET("api/sites")
    suspend fun getSites(): SitesResponseDto

    @POST("api/sites")
    suspend fun createSite(@Body request: CreateSiteRequestDto): DarkSkySiteDto

    @GET("api/sites/{siteId}/reports")
    suspend fun getSiteReports(@Path("siteId") siteId: String): ReportsResponseDto

    @POST("api/sites/{siteId}/reports")
    suspend fun createSiteReport(
        @Path("siteId") siteId: String,
        @Body request: CreateReportRequestDto
    ): SkyReportDto

    @GET("api/expeditions")
    suspend fun getExpeditions(): ExpeditionsResponseDto

    @POST("api/expeditions")
    suspend fun upsertExpedition(@Body request: UpsertExpeditionRequestDto): ExpeditionSyncDto

    @DELETE("api/expeditions/{expeditionId}")
    suspend fun deleteExpedition(@Path("expeditionId") expeditionId: String): DeleteResponseDto
}
