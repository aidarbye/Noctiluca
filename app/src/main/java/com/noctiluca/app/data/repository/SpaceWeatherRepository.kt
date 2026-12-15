package com.noctiluca.app.data.repository

import com.noctiluca.app.data.local.dao.SpaceWeatherDao
import com.noctiluca.app.data.mapper.toDomain
import com.noctiluca.app.data.mapper.toEntity
import com.noctiluca.app.data.remote.NetworkErrorMapper
import com.noctiluca.app.data.remote.api.NoaaSpaceWeatherApi
import com.noctiluca.app.domain.model.AppResult
import com.noctiluca.app.domain.model.KpReading
import com.noctiluca.app.domain.model.SpaceAlert
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SpaceWeatherRepository(
    private val noaaApi: NoaaSpaceWeatherApi,
    private val spaceWeatherDao: SpaceWeatherDao
) {
    companion object {
        private const val FRESHNESS_WINDOW_MS = 5 * 60 * 1000L
    }

    fun observeKpReadings(): Flow<List<KpReading>> {
        return spaceWeatherDao.observeKpReadings().map { list ->
            list.map { it.toDomain() }
        }
    }

    fun observeSpaceAlerts(): Flow<List<SpaceAlert>> {
        return spaceWeatherDao.observeSpaceAlerts().map { list ->
            list.map { it.toDomain() }
        }
    }

    suspend fun refreshSpaceWeather(force: Boolean = false): AppResult<List<KpReading>> {
        val now = System.currentTimeMillis()
        if (!force) {
            val lastFetch = spaceWeatherDao.getLastKpFetchTime() ?: 0L
            if (now - lastFetch < FRESHNESS_WINDOW_MS && lastFetch > 0L) {
                return AppResult.Success(emptyList())
            }
        }
        return try {
            val (kpDtos, alertDtos) = coroutineScope {
                val kpDeferred = async { noaaApi.getPlanetaryKIndex() }
                val alertsDeferred = async { runCatching { noaaApi.getSpaceWeatherAlerts() }.getOrDefault(emptyList()) }
                kpDeferred.await() to alertsDeferred.await()
            }
            val recentKpEntities = kpDtos.takeLast(24).map { it.toEntity(now) }
            val recentAlertEntities = alertDtos.take(12).map { it.toEntity(now) }
            spaceWeatherDao.replaceWeatherSnapshot(recentKpEntities, recentAlertEntities)
            AppResult.Success(recentKpEntities.map { it.toDomain() })
        } catch (t: Throwable) {
            NetworkErrorMapper.toError(t)
        }
    }
}
