package com.noctiluca.app.data.repository

import com.noctiluca.app.data.local.dao.DarkSkySiteDao
import com.noctiluca.app.data.local.entity.HourlyForecastEntity
import com.noctiluca.app.data.local.preferences.UserPreferencesStore
import com.noctiluca.app.data.mapper.toDomain
import com.noctiluca.app.data.mapper.toEntity
import com.noctiluca.app.data.remote.NetworkErrorMapper
import com.noctiluca.app.data.remote.api.NoctilucaBackendApi
import com.noctiluca.app.data.remote.api.OpenMeteoApi
import com.noctiluca.app.data.remote.dto.CreateReportRequestDto
import com.noctiluca.app.data.remote.dto.CreateSiteRequestDto
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.DarkSkySite
import com.noctiluca.app.domain.model.HourlySkySlot
import com.noctiluca.app.domain.model.SkyReport
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.math.roundToInt

class DarkSkySiteRepository(
    private val backendApi: NoctilucaBackendApi,
    private val openMeteoApi: OpenMeteoApi,
    private val siteDao: DarkSkySiteDao,
    private val preferencesStore: UserPreferencesStore
) {
    companion object {
        private const val SITES_FRESHNESS_MS = 3 * 60 * 1000L
        private const val FORECAST_FRESHNESS_MS = 10 * 60 * 1000L
    }

    fun observeSites(): Flow<List<DarkSkySite>> {
        return siteDao.observeSites().map { list -> list.map { it.toDomain() } }
    }

    fun observeSite(siteId: String): Flow<DarkSkySite?> {
        return siteDao.observeSiteById(siteId).map { it?.toDomain() }
    }

    fun observeHourlyForecast(siteId: String): Flow<List<HourlySkySlot>> {
        return siteDao.observeHourlyForecast(siteId).map { list -> list.map { it.toDomain() } }
    }

    fun observeReports(siteId: String): Flow<List<SkyReport>> {
        return siteDao.observeReportsForSite(siteId).map { list -> list.map { it.toDomain() } }
    }

    suspend fun refreshSites(force: Boolean = false): AppResult<Unit> {
        val now = System.currentTimeMillis()
        val existingList = siteDao.getAllSitesSnapshot()
        if (!force && existingList.isNotEmpty()) {
            val lastFetch = preferencesStore.getLastSitesFetchAt()
            if (now - lastFetch < SITES_FRESHNESS_MS) {
                return AppResult.Success(Unit)
            }
        }
        return try {
            val response = backendApi.getSites()
            val existingById = existingList.associateBy { it.id }
            val merged = response.sites.map { dto -> dto.toEntity(existingById[dto.id]) }
            siteDao.upsertSites(merged)
            preferencesStore.setLastSitesFetchAt(now)
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            NetworkErrorMapper.toError(t)
        }
    }

    suspend fun refreshSiteForecast(siteId: String, force: Boolean = false): AppResult<Unit> {
        val site = siteDao.getSiteById(siteId)
            ?: return AppResult.Error("Dark-sky site not found locally.")
        val now = System.currentTimeMillis()
        val lastFetched = site.lastForecastFetchedAt ?: 0L
        if (!force && now - lastFetched < FORECAST_FRESHNESS_MS && lastFetched > 0L) {
            return AppResult.Success(Unit)
        }
        return try {
            val dto = openMeteoApi.getSkyForecast(
                latitude = site.latitude,
                longitude = site.longitude
            )
            val current = dto.current
            val cloudCover = current?.cloudCover ?: 0
            val tempC = current?.temperature2m ?: 0.0
            val windKmh = current?.windSpeed10m ?: 0.0
            val visKm = ((current?.visibility ?: 10000.0) / 1000.0 * 10.0).roundToInt() / 10.0
            val sunset = dto.daily?.sunset?.firstOrNull()?.substringAfter("T", "") ?: "--:--"
            val sunrise = dto.daily?.sunrise?.firstOrNull()?.substringAfter("T", "") ?: "--:--"

            val hourly = dto.hourly
            val slots = mutableListOf<HourlyForecastEntity>()
            if (hourly != null) {
                val count = minOf(
                    hourly.time.size,
                    hourly.cloudCover.size,
                    hourly.temperature2m.size,
                    hourly.visibility.size
                )
                val stepSlots = (0 until count step 2).take(12)
                stepSlots.forEachIndexed { order, index ->
                    val rawTime = hourly.time[index]
                    val label = rawTime.substringAfter("T", rawTime).take(5)
                    val slotVisKm = (hourly.visibility[index] / 1000.0 * 10.0).roundToInt() / 10.0
                    slots.add(
                        HourlyForecastEntity(
                            siteId = siteId,
                            timeLabel = label,
                            cloudCoverPercent = hourly.cloudCover[index],
                            temperatureC = hourly.temperature2m[index],
                            visibilityKm = slotVisKm,
                            slotOrder = order
                        )
                    )
                }
            }

            siteDao.saveSiteForecast(
                siteId = siteId,
                cloudCover = cloudCover,
                visibilityKm = visKm,
                tempC = tempC,
                windKmh = windKmh,
                sunset = sunset,
                sunrise = sunrise,
                fetchedAt = now,
                slots = slots
            )
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            NetworkErrorMapper.toError(t)
        }
    }

    suspend fun refreshSiteReports(siteId: String): AppResult<Unit> {
        return try {
            val response = backendApi.getSiteReports(siteId)
            siteDao.replaceReportsForSite(siteId, response.reports.map { it.toEntity() })
            AppResult.Success(Unit)
        } catch (t: Throwable) {
            NetworkErrorMapper.toError(t)
        }
    }

    suspend fun toggleFavorite(siteId: String, currentFavorite: Boolean) {
        siteDao.setFavorite(siteId, !currentFavorite)
    }

    suspend fun createSite(
        name: String,
        region: String,
        latitude: Double,
        longitude: Double,
        bortleClass: Int,
        elevationMeters: Int,
        description: String
    ): AppResult<DarkSkySite> {
        return try {
            val dto = backendApi.createSite(
                CreateSiteRequestDto(
                    name = name.trim(),
                    region = region.trim(),
                    latitude = latitude,
                    longitude = longitude,
                    bortleClass = bortleClass,
                    elevationMeters = elevationMeters,
                    description = description.trim()
                )
            )
            val entity = dto.toEntity(existing = null)
            siteDao.upsertSite(entity)
            AppResult.Success(entity.toDomain())
        } catch (t: Throwable) {
            val error = NetworkErrorMapper.toError(t)
            if (error.statusCode == 401) {
                preferencesStore.clearSession()
            }
            error
        }
    }

    suspend fun submitReport(
        siteId: String,
        observedBortle: Int,
        transparencyRating: Int,
        seeingRating: Int,
        notes: String
    ): AppResult<SkyReport> {
        return try {
            val dto = backendApi.createSiteReport(
                siteId = siteId,
                request = CreateReportRequestDto(
                    observedBortle = observedBortle,
                    transparencyRating = transparencyRating,
                    seeingRating = seeingRating,
                    notes = notes.trim()
                )
            )
            val entity = dto.toEntity()
            siteDao.insertReport(entity)
            siteDao.refreshReportCount(siteId)
            AppResult.Success(entity.toDomain())
        } catch (t: Throwable) {
            val error = NetworkErrorMapper.toError(t)
            if (error.statusCode == 401) {
                preferencesStore.clearSession()
            }
            error
        }
    }
}
